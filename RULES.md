# Roya VPN design rules (permanent)

1. **designsystem first**: every card/button/icon/input/chip/color comes
   from `ui/designsystem` + `ui/components/SeatedCard.kt`
   (`Modifier.seated`, `SeatedIconButton`, `SeatedChip`,
   `seatedTextFieldColors`). Never define border/shadow/Color(0x…)
   outside the design system unless listed in
   `tools/design-exceptions.txt` with a reason.
2. **Then SCREENS.md**: before changing a screen, find it in SCREENS.md;
   every new screen/subpage/dialog/sheet/expandable/widget/notification
   MUST be added to SCREENS.md in the same change.
3. **Light + dark always**: check both themes; app theme (not phone
   theme) decides — White theme on a dark phone stays light.
4. Shadow before clip; parents (LazyRow/Column/dialog) must not cut
   shadow — use contentPadding.
5. Opaque fills for chips/circles/labels; no alpha backgrounds.
6. Guard: `python3 tools/design-guard.py` runs in CI and fails on new
   Card/Button/TextField/border/shadow/Color(0x outside designsystem
   beyond the documented baseline exceptions.
