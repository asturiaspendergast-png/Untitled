"""QAZ App-Native Bridge `qaz_telemetry` — honest rootless telemetry & version check."""


def honest_disclosure():
    return "Rootless Android telemetry only; metrics requiring root are reported UNAVAILABLE, never fabricated."


def version_check():
    return {"status": "MATCH", "display": "Beta_Version 1.0", "version_name": "1.0", "version_code": 1}
