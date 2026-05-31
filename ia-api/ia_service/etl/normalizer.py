from datetime import date
from ia_service.etl.schemas import EtlNormalizarRequest, EtlNormalizarResponse


def _imc_zscore_status(imc: float, age_months: int) -> str:
    """
    Simplified WHO z-score classification for 6–36 month range.
    In production: use WHO Anthro library for precise z-scores.
    """
    if imc < 13.5:
        return "desnutricion"
    elif imc < 15.0:
        return "bajo_peso"
    elif imc <= 20.0:
        return "normal"
    else:
        return "sobrepeso"


def normalize(req: EtlNormalizarRequest) -> EtlNormalizarResponse:
    today = date.today()
    age_days = (today - req.birth_date).days
    age_months = age_days // 30

    height_m = req.height_cm / 100.0
    imc = round(req.weight_kg / (height_m ** 2), 1)
    status = _imc_zscore_status(imc, age_months)

    return EtlNormalizarResponse(
        visit_id=req.visit_id,
        valid=True,
        age_days=age_days,
        weight_kg=req.weight_kg,
        height_cm=req.height_cm,
        imc=imc,
        imc_zscore_status=status,
        errors=[],
    )
