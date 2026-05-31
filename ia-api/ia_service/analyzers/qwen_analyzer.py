import logging
import json
import re
from ia_service.analyzers.base import BaseAnalyzer, AnalysisResult

logger = logging.getLogger(__name__)

_PALLOR_LEVELS = {"normal", "leve", "moderado", "severo"}
_RISK_LEVELS   = {"bajo", "moderado", "alto"}

_VISION_PROMPT = """Analiza la imagen de conjuntiva ocular de este niño para detectar palidez,
indicador de anemia. Observa el color de la conjuntiva palpebral inferior.

Responde ÚNICAMENTE con JSON válido, sin texto adicional:
{
  "pallor_level": "normal|leve|moderado|severo",
  "pallor_score": 0.00,
  "confidence": 0.00,
  "observations": "descripción breve en español"
}

Criterios:
- normal: conjuntiva rosada-rojiza, bien irrigada
- leve: coloración ligeramente pálida
- moderado: palidez evidente, reducción clara de irrigación
- severo: muy pálida, casi sin color rosado"""

_RISK_PROMPT = """Eres especialista en anemia infantil (NTS-CRED N°134-MINSA/2017).

FRAGMENTOS DE REFERENCIA CLÍNICA:
{context}

DATOS DEL NIÑO:
- Edad: {age_days} días ({age_months} meses aprox.)
- Palidez conjuntival: {pallor_level} (score: {pallor_score})
- Peso: {weight_kg} kg | Talla: {height_cm} cm

Clasifica el RIESGO DE ANEMIA. Responde ÚNICAMENTE con JSON válido:
{{
  "risk_level": "bajo|moderado|alto",
  "determinant_factors": ["factor1", "factor2"],
  "justification_text": "explicación clínica en español",
  "recommended_action": "acción recomendada según NTS-CRED"
}}"""


class QwenAnalyzer(BaseAnalyzer):
    """
    Real analyzer using Qwen2.5-VL-7B-Instruct.
    Loaded lazily on first call. Requires GPU with >=14GB VRAM.
    """

    def __init__(self):
        self._model = None
        self._processor = None
        self._rag = None

    def _load_model(self):
        import torch
        from transformers import AutoProcessor, Qwen2_5_VLForConditionalGeneration

        logger.info("Cargando Qwen2.5-VL-7B-Instruct (primera inferencia, ~30s)...")
        model_name = "Qwen/Qwen2.5-VL-7B-Instruct"
        self._processor = AutoProcessor.from_pretrained(model_name)
        self._model = Qwen2_5_VLForConditionalGeneration.from_pretrained(
            model_name,
            torch_dtype=torch.float16,
            device_map="auto",
        )
        self._model.eval()
        logger.info("Modelo cargado correctamente")

    def _load_rag(self):
        from ia_service.rag.retriever import NtsCREDRetriever
        self._rag = NtsCREDRetriever()
        logger.info("RAG retriever inicializado")

    def _generate(self, messages: list, max_new_tokens: int = 300) -> str:
        import torch

        # Collect images from messages that carry them
        images = [
            c["image"]
            for msg in messages
            if isinstance(msg.get("content"), list)
            for c in msg["content"]
            if c.get("type") == "image"
        ]

        text = self._processor.apply_chat_template(
            messages, tokenize=False, add_generation_prompt=True
        )
        inputs = self._processor(
            text=[text],
            images=images if images else None,
            return_tensors="pt",
        )
        inputs = {k: v.to(self._model.device) for k, v in inputs.items()}

        with torch.no_grad():
            output_ids = self._model.generate(**inputs, max_new_tokens=max_new_tokens)

        # Decode only the newly generated tokens (skip the prompt)
        input_len = inputs["input_ids"].shape[1]
        new_tokens = output_ids[0][input_len:]
        return self._processor.decode(new_tokens, skip_special_tokens=True).strip()

    @staticmethod
    def _extract_json(text: str) -> dict:
        """Extract JSON from model output. Tries direct parse, then regex fallback."""
        text = text.strip()
        try:
            return json.loads(text)
        except json.JSONDecodeError:
            pass
        # Try to find the first {...} block in the output
        match = re.search(r'\{[^{}]+\}', text, re.DOTALL)
        if match:
            try:
                return json.loads(match.group())
            except json.JSONDecodeError:
                pass
        return {}

    async def analyze(self, visit_data: "VisitInferenceData") -> AnalysisResult:  # type: ignore[override]
        import asyncio
        from ia_service.db.clinical_read_repo import VisitInferenceData as _VID

        visit_id    = str(visit_data.visit_id)
        storage_path = visit_data.storage_path
        age_days    = (
            (__import__("datetime").date.today() - visit_data.birth_date).days
            if visit_data.birth_date else None
        )
        weight_kg   = visit_data.weight_kg
        height_cm   = visit_data.height_cm

        if self._model is None:
            self._load_model()
        if self._rag is None:
            self._load_rag()

        # ── Step 1: Vision analysis (pallor from image) ──────────────────────
        pallor_level = "moderado"
        pallor_score = 0.5
        confidence   = 0.5
        observations = "Sin imagen disponible"

        if storage_path:
            from PIL import Image as PILImage
            try:
                img = PILImage.open(storage_path).convert("RGB")
                img.thumbnail((512, 512))  # resize for memory efficiency

                vision_messages = [{
                    "role": "user",
                    "content": [
                        {"type": "image", "image": img},
                        {"type": "text",  "text": _VISION_PROMPT},
                    ],
                }]
                # Run blocking model inference in thread pool to avoid blocking the event loop
                raw_vision = await asyncio.get_event_loop().run_in_executor(
                    None, lambda: self._generate(vision_messages, max_new_tokens=200)
                )
                vision_data = self._extract_json(raw_vision)
                pallor_level = vision_data.get("pallor_level", "moderado").lower()
                pallor_score = float(vision_data.get("pallor_score", 0.5))
                confidence   = float(vision_data.get("confidence", 0.5))
                observations = vision_data.get("observations", "")
                # Guard against unexpected model output
                if pallor_level not in _PALLOR_LEVELS:
                    pallor_level = "moderado"
            except Exception as e:
                logger.error(f"Error en análisis visual {visit_id}: {e}", exc_info=True)

        # ── Step 2: Risk classification with RAG context ──────────────────────
        context_fragments = self._rag.retrieve(
            query=f"anemia niño palidez {pallor_level} {age_days or 0} días",
            n_results=4,
        )
        context_text = (
            "\n---\n".join(context_fragments) if context_fragments else "Sin contexto disponible."
        )

        age_months = round((age_days or 0) / 30.4)
        risk_prompt = _RISK_PROMPT.format(
            context=context_text,
            age_days=age_days or "desconocido",
            age_months=age_months,
            pallor_level=pallor_level,
            pallor_score=pallor_score,
            weight_kg=weight_kg or "desconocido",
            height_cm=height_cm or "desconocido",
        )

        risk_messages = [{"role": "user", "content": risk_prompt}]
        raw_risk = await asyncio.get_event_loop().run_in_executor(
            None, lambda: self._generate(risk_messages, max_new_tokens=350)
        )
        risk_data = self._extract_json(raw_risk)

        risk_level = risk_data.get("risk_level", "moderado").lower()
        if risk_level not in _RISK_LEVELS:
            risk_level = "moderado"

        return AnalysisResult(
            pallor_level=pallor_level,
            pallor_score=pallor_score,
            risk_level=risk_level,
            determinant_factors=risk_data.get("determinant_factors", []),
            justification_text=risk_data.get("justification_text", observations),
            recommended_action=risk_data.get(
                "recommended_action", "Consultar con profesional de salud"
            ),
            model_version="qwen2.5-vl-7b-instruct",
        )
