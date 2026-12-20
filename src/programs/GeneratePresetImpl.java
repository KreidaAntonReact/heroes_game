package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.GeneratePreset;

import java.util.*;
import java.util.stream.IntStream;

public class GeneratePresetImpl implements GeneratePreset {

    @Override
    public Army generate(List<Unit> unitList, int maxPoints) {
        List<Unit> listUnitForSort = new ArrayList<Unit>(unitList);
        listUnitForSort.sort(comparatorUnit.reversed());

        List<Integer> cellIndexes = new ArrayList<Integer>(IntStream.range(0, COUNT_CELL).boxed().toList());

        Collections.shuffle(cellIndexes);

        int remainingPoint = maxPoints;
        ArrayList<Unit> armyList = new ArrayList<Unit>();

        for(Unit unit : listUnitForSort) {
            int countCurrentType = 0;

            while (countCurrentType < MAX_UNITS_PER_TYPE && unit.getCost() <= remainingPoint) {
                String nameUnit = String.format("%s %d", unit.getUnitType(), countCurrentType + 1);

                int cellIndex = cellIndexes.indexOf(armyList.size());

                int cordX = cellIndex % COMPUTER_COLUMNS;
                int cordY = cellIndex / COMPUTER_COLUMNS;

                armyList.add(createUnitCopy(unit, nameUnit, cordX, cordY));

                countCurrentType++;
                remainingPoint -= unit.getCost();
            }
        }

        Army resultArmy = new Army(armyList);
        resultArmy.setPoints(maxPoints - remainingPoint);

        return resultArmy;
    }

    private final Comparator<Unit> comparatorUnit = (u1, u2) -> {
        double attackWithCostFirstUnit = (double) u1.getBaseAttack() / u1.getCost();
        double attackWithCostSecondUnit = (double) u2.getBaseAttack() / u2.getCost();

        int firstResult = Double.compare(attackWithCostFirstUnit, attackWithCostSecondUnit);

        if(firstResult != 0) {
            return firstResult;
        }

        double healthWithCostFirst = (double)  u1.getHealth() / u1.getCost();
        double healthWithCostSecond = (double)  u2.getHealth() / u2.getCost();

        return Double.compare(healthWithCostFirst, healthWithCostSecond);
    };

    private Unit createUnitCopy(Unit template, String name, int xCoordinate, int yCoordinate) {
        return new Unit(
                name,
                template.getUnitType(),
                template.getHealth(),
                template.getBaseAttack(),
                template.getCost(),
                template.getAttackType(),
                template.getAttackBonuses(),
                template.getDefenceBonuses(),
                xCoordinate,
                yCoordinate
        );
    }

    private static final int MAX_UNITS_PER_TYPE = 11;
    private static final int COMPUTER_COLUMNS = 3;
    private static final int FIELD_HEIGHT = 21;
    private static final int COUNT_CELL = COMPUTER_COLUMNS * FIELD_HEIGHT;
}