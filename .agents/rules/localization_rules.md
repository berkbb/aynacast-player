# Localisation rules

- Turkish is the default language; English and Romanian stand beside it. All three hold exactly the
  same texts.
- A new text is a function in `AppStrings`, implemented in `StringsTr.kt`, `StringsEn.kt` and
  `StringsRo.kt` in the same change, and reached through a one-line function in `AirPlayStrings`.
  No text is written in `AirPlayStrings` or in a screen.
- `values/strings.xml` (Turkish), `values-en/` and `values-ro/` contain the same keys;
  `AirPlayStringsTest` checks this and that no text is blank.
- Names from a device or a service (device names, track titles, language names in their own
  language) are shown as they are.
- Dates and numbers are formatted with `AppLanguage.locale`; anything that is not for reading
  (keys, comparisons, file names) uses `Locale.ROOT`.
