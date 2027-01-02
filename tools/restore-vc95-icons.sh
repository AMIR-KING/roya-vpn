#!/bin/sh
# vc174: icon system exact vc95 (commit 9e58fae). Binary facet PNGs
# cannot ride the text snapshot push, so CI restores them from the
# vc95 tree already in this repo history before building.
set -eu
git checkout 9e58fae -- \
  shared/src/commonMain/composeResources/drawable/ic_roya_facet_black.png \
  shared/src/commonMain/composeResources/drawable/ic_roya_facet_blue.png \
  shared/src/commonMain/composeResources/drawable/ic_roya_facet_gold.png \
  shared/src/commonMain/composeResources/drawable/ic_roya_facet_green.png \
  shared/src/commonMain/composeResources/drawable/ic_roya_facet_orange.png \
  shared/src/commonMain/composeResources/drawable/ic_roya_facet_pink.png \
  shared/src/commonMain/composeResources/drawable/ic_roya_facet_purple.png \
  shared/src/commonMain/composeResources/drawable/ic_roya_facet_red.png \
  shared/src/commonMain/composeResources/drawable/ic_roya_facet_turquoise.png \
  shared/src/commonMain/composeResources/drawable/ic_roya_facet_white.png
rm -rf assets/app_icons
