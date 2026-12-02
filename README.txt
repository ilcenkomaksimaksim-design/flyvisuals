Fly Visuals — Fabric мод для Minecraft 1.21.4

Сборка (нужны JDK 21 и интернет):
  1. Положите папку проекта рядом с gradle (или скопируйте src/ в шаблон fabric-example-mod 1.21.4).
  2. gradle wrapper          (один раз, если нет gradlew)
  3. ./gradlew build         (Windows: gradlew.bat build)
  4. Готовый мод: build/libs/flyvisuals-1.0.0.jar -> в папку mods
Нужны: Fabric Loader 0.16+, Fabric API.
Меню: Right Shift (клавишу можно сменить в настройках управления).
Работают сейчас: Jump Circles, Jump Particles. Остальные — заготовки: логика в Modules.java.
