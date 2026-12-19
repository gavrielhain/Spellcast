# Spell review sheets

Each row is one spell, combo or triple: the cast, the flight (or the effect it leaves) and the impact.
They are drawn by `SpellSheetTest` on the High graphics level.

Make them again with:

```
gradle testDebugUnitTest --tests '*SpellSheetTest' -Dspell.group=spells -Dspell.sheets=1
gradle testDebugUnitTest --tests '*SpellSheetTest' -Dspell.group=combos -Dspell.sheets=1
gradle testDebugUnitTest --tests '*SpellSheetTest' -Dspell.group=triples -Dspell.sheets=1
```

| Sheet | What it shows |
|---|---|
| [spells_1](spells_1.jpg) … [spells_4](spells_4.jpg) | every spell |
| [combos_1](combos_1.jpg) … [combos_4](combos_4.jpg) | the classic two-spell combos and one combo for each element reaction |
| [triples_1](triples_1.jpg) … [triples_3](triples_3.jpg) | every triple combo, the meteor and the nova |
