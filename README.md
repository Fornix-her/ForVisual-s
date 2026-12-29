# ForVisual (Minecraft 26.1.2, Fabric)

Код ещё ни разу не компилировался.

## Получить JAR через GitHub
1. Создайте репозиторий на github.com.
2. Загрузите в него всё содержимое этой папки, включая скрытую `.github`.
3. Вкладка Actions → build → Run workflow.
4. Скачайте артефакт ForVisual, внутри `ForVisual-26.1.2.jar`.

## Или на компьютере (нужен JDK 25)
`gradlew build` (Windows) или `./gradlew build`. Результат в `build/libs/`.

## Установка
Поставьте Fabric Loader для 26.1.2, положите в `mods` JAR и Fabric API. Меню: правый Shift.

## Реализовано в коде
FPS, CPS, XYZ, скорость, направление, броня, эффекты, Keystrokes, пинг, часы (реальное время), биом,
Fullbright, свой прицел, Damage Tint, Toggle Sprint, ClickGUI с категориями, поиском, переключателями,
цветом, прозрачностью, перетаскиванием HUD и сохранением настроек.

## Пока не сделано
Dynamic FOV, Hit Color, настройка частиц, Custom Nametags, Entity Highlight, современные шрифты.

## Новое
- Elytra Swap (G), Zoom (C)
- HUD и кнопка ForVisual в главном меню
- Тотемы, стрелы, память, время в игре, предупреждение о броне

## 26.1.2-plus
- Мир: конус-шляпа, Target ESP, Hit Bubble, нимб, частицы вокруг игрока
- HUD: Combo, общий масштаб
- Меню: поиск, правый клик открывает настройки, скорость анимации
- Экспорт и импорт: config/forvisual-export.json
