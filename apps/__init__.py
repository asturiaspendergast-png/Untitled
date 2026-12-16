"""Individual app entry points for the QAZ and Vera suites.

The package does not own application source. Each module is a thin launch or
read surface over a canonical package that stays where it is:

``qaz_book``       reads ``split_repos/qaz-persona/juniper_breeze``
``qaz_persona``    opens a small standalone session over ``qaz_persona``
``qaz_terminal``   starts the real StitchRIP terminal with a QAZ config home
``qaz_calculator`` evaluates one expression or a small REPL
``vera_panel``     starts the session with the opt-in Vera panel
``vera_body``      runs the Vera rig contract check

``python3 -m apps`` lists the suites from ``applications/suites.json``.
"""

__all__ = ["catalog"]
