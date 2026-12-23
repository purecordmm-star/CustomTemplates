# CustomTemplates Datapack

Рабочие datapack-файлы находятся в `src/main/resources/datapack`. Плагин устанавливает их в `datapacks/CustomTemplates` папки основного мира и выполняет перезагрузку данных Paper.

Datapack регистрирует три узора:
- `customtemplates:royal`
- `customtemplates:knight`
- `customtemplates:dragon`

В нём также находятся три рецепта `minecraft:smithing_trim`. Это только рецепты применения узора в кузнечном столе. Рецепты создания шаблонов не добавляются — их владелец сервера настраивает через CustomCraft.

Все три рецепта используют тег `minecraft:trim_materials`, поэтому сохраняется совместимость с ванильными материалами окраски.
