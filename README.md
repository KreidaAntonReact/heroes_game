# Heroes Battle: алгоритмы студенческого проекта

В проекте реализованы четыре алгоритма из задания. Исходный код лежит в `src/programs/`, собранный JAR — в корне репозитория: `heroes_student_task.jar`.

Поле боя: ширина `WIDTH = 27` (`x = 0..26`), высота `HEIGHT = 21` (`y = 0..20`). Армия компьютера стоит слева на `x = 0..2`, армия игрока — справа на `x = 24..26`.

## Структура

```text
heroes_student_task/
  README.md
  heroes_student_task.jar
  libs/heroes_task_lib-1.0-SNAPSHOT.jar
  src/programs/
    GeneratePresetImpl.java
    SimulateBattleImpl.java
    SuitableForAttackUnitsFinderImpl.java
    UnitTargetPathFinderImpl.java
```

## 1. Генерация армии компьютера

Класс: `GeneratePresetImpl`  
Метод: `generate(List<Unit> unitList, int maxPoints)`

Используется жадный алгоритм. Типы юнитов сортируются по убыванию эффективности:

1. сначала по отношению `атака / стоимость`;
2. при равенстве — по отношению `здоровье / стоимость`.

После сортировки алгоритм идёт по списку и набирает юнитов текущего типа, пока не кончится бюджет `maxPoints` или не будет взято 11 юнитов этого типа. Каждый юнит получает уникальное имя вида `Knight 1` и ставится на свободную клетку из заранее перемешанного списка координат армии компьютера.

```java
listUnitForSort.sort(comparatorUnit.reversed());

while (countCurrentType < MAX_UNITS_PER_TYPE && unit.getCost() <= remainingPoint) {
    String nameUnit = String.format("%s %d", unit.getUnitType(), countCurrentType + 1);
    int cellIndex = cellIndexes.get(armyList.size());
    int cordX = cellIndex % COMPUTER_COLUMNS;
    int cordY = cellIndex / COMPUTER_COLUMNS;

    armyList.add(createUnitCopy(unit, nameUnit, cordX, cordY));
    remainingPoint -= unit.getCost();
    countCurrentType++;
}
```

Компаратор:

```java
double attackRatio1 = (double) u1.getBaseAttack() / u1.getCost();
double attackRatio2 = (double) u2.getBaseAttack() / u2.getCost();
int byAttack = Double.compare(attackRatio1, attackRatio2);

if (byAttack != 0) {
    return byAttack;
}

return Double.compare(
        (double) u1.getHealth() / u1.getCost(),
        (double) u2.getHealth() / u2.getCost()
);
```

### Сложность

Пусть `n` — число типов юнитов, `k` — максимум юнитов одного типа (`k = 11`), `c` — число клеток армии компьютера (`c = 3 * 21 = 63`).

- копирование списка типов: `O(n)`;
- сортировка: `O(n log n)`;
- перемешивание клеток: `O(c) = O(1)`, потому что размер поля фиксирован;
- набор армии: не больше `n * k` юнитов, каждый добавляется за `O(1)`.

Итого: `O(n log n + n * k)`. Так как `k` константа, это `O(n log n)`.

## 2. Симуляция боя

Класс: `SimulateBattleImpl`  
Метод: `simulate(Army playerArmy, Army computerArmy)`

Бой идёт раундами, пока у обеих армий есть живые юниты. В начале раунда из каждой армии собирается очередь живых юнитов, отсортированная по убыванию атаки. Дальше ходы чередуются: сначала юнит компьютера, затем юнит игрока. Если у одной армии юниты закончились, оставшиеся юниты другой армии дохаживают раунд.

Мёртвые юниты пропускаются. После атаки, если цель погибла, счётчик живых уменьшается. Бой заканчивается сразу, как только счётчик одной из сторон стал равен нулю.

```java
while (countLiveUnitPlayer > 0 && countLiveUnitComputer > 0) {
    List<Unit> listUnitPlayer = sortedAliveUnits(playerArmy);
    List<Unit> listUnitComputer = sortedAliveUnits(computerArmy);

    int nextIndexPlayer = 0;
    int nextIndexComputer = 0;

    while (nextIndexPlayer < listUnitPlayer.size() || nextIndexComputer < listUnitComputer.size()) {
        nextIndexComputer = skipDeadUnits(listUnitComputer, nextIndexComputer);
        if (nextIndexComputer < listUnitComputer.size()) {
            Unit currentUnitComputer = listUnitComputer.get(nextIndexComputer++);
            if (attackAndCheckKill(currentUnitComputer) && --countLiveUnitPlayer == 0) {
                return;
            }
        }

        nextIndexPlayer = skipDeadUnits(listUnitPlayer, nextIndexPlayer);
        if (nextIndexPlayer < listUnitPlayer.size()) {
            Unit currentUnitPlayer = listUnitPlayer.get(nextIndexPlayer++);
            if (attackAndCheckKill(currentUnitPlayer) && --countLiveUnitComputer == 0) {
                return;
            }
        }
    }
}
```

Пропуск уже убитых в этом раунде юнитов:

```java
private int skipDeadUnits(List<Unit> queue, int index) {
    while (index < queue.size() && !queue.get(index).isAlive()) {
        index++;
    }
    return index;
}
```

### Сложность

Пусть `n` — число юнитов в армии, `R` — число раундов.

- в начале раунда фильтрация живых и сортировка: `O(n log n)`;
- сам раунд проходит не больше `O(n)` ходов;
- `skipDeadUnits` только двигает индекс вперёд и за весь раунд суммарно стоит `O(n)`.

Сложность симуляции без учёта внутренней работы `attack()`: `O(R * n log n)`.  
Вызов `attack()` дополнительно использует алгоритмы поиска цели и пути, их сложность описана ниже.

## 3. Поиск юнитов, подходящих для атаки

Класс: `SuitableForAttackUnitsFinderImpl`  
Метод: `getSuitableUnits(List<List<Unit>> unitsByRow, boolean isLeftArmyTarget)`

Метод возвращает передних живых юнитов атакуемой армии: в каждой горизонтали `y` остаётся тот, кто ближе к атакующему. Мёртвые юниты пропускаются и не закрывают стоящих за ними.

Для каждой горизонтали в `HashMap` хранится текущий лучший кандидат. Если кандидата ещё нет, юнит записывается. Если кандидат уже есть, сравнивается координата `x`:

- `isLeftArmyTarget == true` — атакуют левую армию, ближе больший `x`;
- `isLeftArmyTarget == false` — атакуют правую армию, ближе меньший `x`.

```java
for (List<Unit> columnWithUnits : unitsByRow) {
    for (Unit unit : columnWithUnits) {
        if (!unit.isAlive()) {
            continue;
        }

        int y = unit.getyCoordinate();
        Unit prevUnit = hashMap.get(y);

        if (Objects.isNull(prevUnit)) {
            hashMap.put(y, unit);
            continue;
        }

        boolean isPrevCloser = isLeftArmyTarget
                ? prevUnit.getxCoordinate() > unit.getxCoordinate()
                : prevUnit.getxCoordinate() < unit.getxCoordinate();

        hashMap.put(y, isPrevCloser ? prevUnit : unit);
    }
}

return new ArrayList<>(hashMap.values());
```

Результат возвращается изменяемым списком, потому что игра вызывает на нём `Collections.shuffle`.

### Сложность

Пусть `n` — число юнитов в столбце, `m` — число столбцов атакуемой армии. В этом задании `m = 3`.

Внешний цикл идёт по столбцам, внутренний — по юнитам столбца. Каждый юнит посещается один раз. Поиск и запись в `HashMap` в среднем занимают `O(1)`.

Итого: `O(n * m)`. При фиксированном `m = 3` это линейная сложность `O(n)`.

## 4. Поиск кратчайшего пути до цели

Класс: `UnitTargetPathFinderImpl`  
Метод: `getTargetPath(Unit attackUnit, Unit targetUnit, List<Unit> existingUnitList)`

Используется поиск в ширину (BFS) на сетке. Клетка поля — вершина графа, шаг в соседнюю клетку — ребро. Разрешены 8 направлений, включая диагонали. Каждый шаг стоит одинаково, поэтому BFS находит путь с минимальным числом шагов.

Препятствия — клетки живых юнитов из `existingUnitList`. Клетки атакующего и цели считаются проходимыми. Посещение клетки запоминается в `cameFromList`: если для клетки уже записан предок, повторно в неё не заходим.

```java
while (!queue.isEmpty()) {
    Edge currentEdge = queue.removeFirst();

    for (Edge edge : getNeighborEdges(currentEdge.getX(), currentEdge.getY())) {
        int x = edge.getX();
        int y = edge.getY();

        if (isOutside(x, y)) continue;
        if (blockedList[y][x]) continue;
        if (cameFromList[y][x] != null) continue;

        cameFromList[y][x] = currentEdge;
        queue.add(edge);

        if (x == edgeTargetUnit.getX() && y == edgeTargetUnit.getY()) {
            // путь собирается назад по cameFromList и разворачивается
            return path;
        }
    }
}

return new ArrayList<>();
```

Соседи считаются циклом по смещениям `-1..1`:

```java
for (int stepX = -1; stepX <= 1; stepX++) {
    for (int stepY = -1; stepY <= 1; stepY++) {
        if (stepX == 0 && stepY == 0) continue;
        neighborEdges.add(new Edge(x + stepX, y + stepY));
    }
}
```

Когда цель найдена, путь восстанавливается назад по предкам и разворачивается: в ответе клетки идут от атакующего до цели включительно. Если пути нет, возвращается пустой список.

```java
while (true) {
    path.add(current);
    Edge parent = cameFromList[current.getY()][current.getX()];

    if (parent.getX() == current.getX() && parent.getY() == current.getY()) {
        break;
    }

    current = parent;
}

Collections.reverse(path);
```

### Сложность

Пусть `U` — число юнитов в `existingUnitList`.

- построение карты препятствий: `O(U)`;
- BFS посещает каждую клетку поля не больше одного раза;
- у клетки 8 соседей, проверка соседа стоит `O(1)`;
- восстановление пути проходит только клетки найденного маршрута, их не больше `WIDTH * HEIGHT`.

Число клеток поля фиксировано: `27 * 21 = 567`. Поэтому обход стоит `O(WIDTH * HEIGHT)`, а весь метод — `O(WIDTH * HEIGHT + U)`.

## Сборка JAR

Собранный файл проекта: `heroes_student_task.jar`.

В IntelliJ IDEA: `Build` → `Build Artifacts` → `heroes_student_task:jar` → `Rebuild`.  
Артефакт кладёт JAR в `../heroes/jars/`. Для сдачи тот же файл лежит в корне этого репозитория.
