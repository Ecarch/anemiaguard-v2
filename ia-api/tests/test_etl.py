import pytest
from datetime import date, timedelta
from pydantic import ValidationError
from ia_service.etl.schemas import EtlNormalizarRequest
from ia_service.etl.normalizer import normalize


def make_valid_request(**kwargs):
    defaults = {
        "visit_id": "test-visit-1",
        "birth_date": date.today() - timedelta(days=400),
        "weight_kg": 10.5,
        "height_cm": 78.0,
    }
    defaults.update(kwargs)
    return EtlNormalizarRequest(**defaults)


def test_datos_validos_normalizan_correctamente():
    req = make_valid_request()
    result = normalize(req)
    assert result.valid is True
    assert result.age_days > 0
    assert result.imc > 0
    assert result.imc_zscore_status in {"normal", "bajo_peso", "desnutricion", "sobrepeso"}


def test_edad_menor_180_dias_rechazada():
    with pytest.raises(ValidationError) as exc_info:
        make_valid_request(birth_date=date.today() - timedelta(days=100))
    assert "180" in str(exc_info.value)


def test_edad_mayor_1080_dias_rechazada():
    with pytest.raises(ValidationError) as exc_info:
        make_valid_request(birth_date=date.today() - timedelta(days=1200))
    assert "1080" in str(exc_info.value)


def test_peso_fuera_de_rango_rechazado():
    with pytest.raises(ValidationError):
        make_valid_request(weight_kg=1.0)  # Too low for 6-36 months


def test_talla_fuera_de_rango_rechazada():
    with pytest.raises(ValidationError):
        make_valid_request(height_cm=200.0)  # Too tall


def test_imc_incoherente_rechazado():
    with pytest.raises(ValidationError):
        # 30kg at 50cm = IMC 120 → incoherent
        make_valid_request(weight_kg=30.0, height_cm=50.0)


def test_imc_calculado_correctamente():
    req = make_valid_request(weight_kg=10.0, height_cm=80.0)
    result = normalize(req)
    expected_imc = round(10.0 / (0.80 ** 2), 1)
    assert result.imc == expected_imc
