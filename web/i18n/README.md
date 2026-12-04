# Translations

All English text lives in `web/src.html`. Visible strings go through `T('...')` or `` T`...${x}...` `` (placeholders become `{0}`, `{1}`).
Other languages are dictionaries from English to the translation, stored in `src.html` between `/*I18N_ES*/` and `/*END_I18N_ES*/`.

To add a language:
1. Run `python3 extract.py` here to list every English string in `keys.json`.
2. Translate them into a new dictionary, keeping every `{0}` placeholder and HTML tag.
3. Add it to `const I18N={es:..., xx:{...}}` in `src.html` and add a button to `#langSeg` in Settings.

`es.json` is an editable copy of the Spanish dictionary.
