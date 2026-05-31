"""
RAG pipeline for anemia risk classification — LCEL with correct multi-variable passthrough.

The broken pattern:   retriever | prompt | llm
                      → retriever output replaces the input dict; clinical vars are lost.

The correct pattern:  RunnablePassthrough.assign(context=...) | prompt | llm
                      → original dict is preserved and enriched with 'context'.
"""
from __future__ import annotations

import logging
from typing import Any

from langchain_core.output_parsers import StrOutputParser
from langchain_core.prompts import ChatPromptTemplate
from langchain_core.runnables import RunnablePassthrough
from langchain_openai import ChatOpenAI

from ia_service.config import settings
from ia_service.rag.retriever import NtsCREDRetriever

logger = logging.getLogger(__name__)

# ── Prompt template ───────────────────────────────────────────────────────────

_SYSTEM = (
    "Eres especialista en anemia infantil según la NTS N°134-MINSA/2017-DGIESP. "
    "Respondes SOLO con JSON válido, sin texto adicional ni markdown."
)

_HUMAN = """\
FRAGMENTOS NTS-CRED RELEVANTES:
{context}

DATOS DEL NIÑO:
- Edad: {age_days} días
- Palidez conjuntival: {pallor_level} (score: {pallor_score})
- Peso: {weight_kg} kg  |  Talla: {height_cm} cm  |  Sexo: {sex}

Clasifica el RIESGO DE ANEMIA. Responde SOLO con JSON:
{{"risk_level":"bajo|moderado|alto",
  "determinant_factors":["factor1","factor2"],
  "justification_text":"explicación clínica en español",
  "recommended_action":"acción recomendada según NTS-CRED"}}"""

_PROMPT = ChatPromptTemplate.from_messages([
    ("system", _SYSTEM),
    ("human",  _HUMAN),
])


# ── Helper functions ──────────────────────────────────────────────────────────

def build_retrieval_query(x: dict[str, Any]) -> str:
    """
    Build a semantic search query from the clinical variables.
    Called by the lambda in RunnablePassthrough.assign.
    """
    pallor = x.get("pallor_level", "moderado")
    age    = x.get("age_days", 0)
    age_m  = round(age / 30.4) if age else 0
    return (
        f"anemia infantil palidez conjuntival {pallor} niño {age_m} meses "
        "criterios clasificación riesgo NTS-CRED suplementación hierro"
    )


def format_docs(docs) -> str:
    """Concatenate retrieved fragments into a single context string."""
    if not docs:
        return "Sin fragmentos relevantes disponibles."
    return "\n---\n".join(
        f"[Página {d.metadata.get('page','?')}] {d.page_content}"
        for d in docs
    )


# ── Chain factory ─────────────────────────────────────────────────────────────

def build_chain(retriever=None, llm=None):
    """
    Build the LCEL risk classification chain.
    retriever and llm can be injected for testing.

    Input dict must have keys:
      pallor_level, pallor_score, age_days, weight_kg, height_cm, sex

    Output: raw LLM string (JSON) — caller must parse.
    """
    if retriever is None:
        retriever = NtsCREDRetriever(k=5)
    if llm is None:
        llm = ChatOpenAI(
            base_url=settings.llm_base_url,
            model=settings.llm_model,
            api_key="not-needed",   # local vLLM
            temperature=0.1,
            max_tokens=512,
        )

    chain = (
        RunnablePassthrough.assign(
            context=lambda x: format_docs(
                retriever.invoke(build_retrieval_query(x))
            )
        )
        | _PROMPT
        | llm
        | StrOutputParser()
    )
    return chain
