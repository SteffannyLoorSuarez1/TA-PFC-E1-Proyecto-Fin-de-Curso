"""Valida la propuesta de mensajes; no conecta con RabbitMQ.

Ejecutar desde la raiz: python api/validar-eventos.py
Requiere jsonschema; el verificador de fechas se declara explicitamente.
"""
import copy
import json
import pathlib
import re
from datetime import datetime
from jsonschema import Draft202012Validator, FormatChecker

checker = FormatChecker()

@checker.checks("date-time")
def fecha_con_zona(value):
    if not isinstance(value, str):
        return True
    if not re.fullmatch(r"\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}(?:\.\d+)?(?:Z|[+-]\d{2}:\d{2})", value):
        return False
    try:
        return datetime.fromisoformat(value.replace("Z", "+00:00")).utcoffset() is not None
    except ValueError:
        return False

source = pathlib.Path(__file__).with_name("eventos.schema.json")
schema = json.loads(source.read_text(encoding="utf-8"))
Draft202012Validator.check_schema(schema)
validator = Draft202012Validator(schema, format_checker=checker)
examples = schema["examples"]
for example in examples:
    validator.validate(example)

invalid = []
for key, value in [("tipo", "evento.inexistente"), ("eventId", "id-no-uuid"),
                   ("versionEvento", 0), ("versionEsquema", 2), ("ocurridoEn", "sin-fecha")]:
    example = copy.deepcopy(examples[0])
    example[key] = value
    invalid.append(example)
example = copy.deepcopy(examples[2])
example["datos"]["estado"] = "APROBADO"
invalid.append(example)
example = copy.deepcopy(examples[0])
example["datos"]["token"] = "no-admitido"
invalid.append(example)
for index, example in enumerate(invalid, 1):
    if not list(validator.iter_errors(example)):
        raise AssertionError(f"Se acepto el caso negativo {index}")
print(json.dumps({"ejemplos_validos": len(examples), "casos_invalidos_rechazados": len(invalid),
                  "alcance": "Esquemas propuestos, sin ejecucion de broker ni consumidores"}, ensure_ascii=False))
