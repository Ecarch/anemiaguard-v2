from pydantic import BaseModel, field_validator, model_validator
from typing import Optional
from datetime import date


class NutritionalDataInput(BaseModel):
    iron_supplementation: Optional[bool] = None
    last_supplement_date: Optional[date] = None
    complementary_feeding: Optional[bool] = None
    diarrhea_last_2w: Optional[bool] = None
    parasitosis: Optional[bool] = None


class EtlNormalizarRequest(BaseModel):
    visit_id: str
    birth_date: date
    weight_kg: float
    height_cm: float
    nutritional_data: Optional[NutritionalDataInput] = None

    @field_validator("birth_date")
    @classmethod
    def birth_date_en_rango(cls, v: date) -> date:
        from datetime import date as Date
        days = (Date.today() - v).days
        if not (180 <= days <= 1080):
            raise ValueError(
                f"Edad {days} días fuera del rango NTS-CRED (180–1080 días = 6–36 meses)"
            )
        return v

    @field_validator("weight_kg")
    @classmethod
    def peso_en_rango(cls, v: float) -> float:
        if not (2.0 <= v <= 30.0):
            raise ValueError(f"Peso {v} kg fuera del rango esperado para niño 6–36 meses (2–30 kg)")
        return round(v, 2)

    @field_validator("height_cm")
    @classmethod
    def talla_en_rango(cls, v: float) -> float:
        if not (40.0 <= v <= 130.0):
            raise ValueError(f"Talla {v} cm fuera del rango esperado (40–130 cm)")
        return round(v, 1)

    @model_validator(mode="after")
    def imc_coherente(self) -> "EtlNormalizarRequest":
        """Peso/talla ratio sanity check (no diagnóstico clínico — solo coherencia)."""
        height_m = self.height_cm / 100.0
        imc = self.weight_kg / (height_m ** 2)
        if not (8.0 <= imc <= 30.0):
            raise ValueError(
                f"IMC {imc:.1f} incoherente para niño (peso/talla inconsistentes)"
            )
        return self


class EtlNormalizarResponse(BaseModel):
    visit_id: str
    valid: bool
    age_days: int
    weight_kg: float
    height_cm: float
    imc: float
    imc_zscore_status: str  # "normal" | "bajo_peso" | "desnutricion" | "sobrepeso"
    errors: list[str]
