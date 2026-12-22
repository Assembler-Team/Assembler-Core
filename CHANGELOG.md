# Changelog

## 1.0.1
- made it a config library too

## 1.0.0
- Breaking: Dear ImGui now lives in `com.macuguita.imgui` (artifacts `com.macuguita:assembler-imgui-*`, a relocated copy of imgui-java 1.90.0), so it no longer conflicts with other mods that bundle their own. Change `import imgui.` to `import com.macuguita.imgui.` and depend on Assembler Core 1.0.0 or newer

## 0.1.6
- lower text rendering

## 0.1.5
- Renamed to Assembler Core: the mod id, resource namespace and Java package are now `assembler_core`
- Textured dropdown menus: `ImGuiWidgets.beginDropdown`, `dropdownOption` and `endDropdown`
- Tooltips look like Minecraft's own

## 0.1.4
- Cleanup
- Nullability fixes

## 0.1.3
- Add `ImGuiSprite#withCroppedBorders` and `ImGuiSprite#withCutouts`
- Add `ImGuiDebug#atlases` to look at the render atlas and the text cache
- Fix tiled sprites being stretched once they needed more than 4096 tiles
- Fix tooltips losing their padding when opened from a window without any

## 0.1.2
- Fix an erroneous annotation

## 0.1.1
- Add contracts to the api

## 0.1.0
- Initial release
