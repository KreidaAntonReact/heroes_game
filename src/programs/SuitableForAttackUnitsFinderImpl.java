package programs;

import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.SuitableForAttackUnitsFinder;

import java.util.*;

public class SuitableForAttackUnitsFinderImpl implements SuitableForAttackUnitsFinder {

    @Override
    public List<Unit> getSuitableUnits(List<List<Unit>> unitsByRow, boolean isLeftArmyTarget) {
        Map<Integer, Unit> hashMap = new HashMap<Integer, Unit>();

        for(List<Unit> columnWithUnits : unitsByRow) {
            for(Unit unit : columnWithUnits) {
                if(!unit.isAlive()) {
                    continue;
                }

                int candidateYCordUnit = unit.getyCoordinate();
                Unit prevUnit = hashMap.get(candidateYCordUnit);

                if(Objects.isNull(prevUnit)) {
                    hashMap.put(candidateYCordUnit, unit);
                    continue;
                }

                boolean isPrevCloser = isLeftArmyTarget ? prevUnit.getxCoordinate() > unit.getxCoordinate() : prevUnit.getxCoordinate() < unit.getxCoordinate();

                hashMap.put(candidateYCordUnit, isPrevCloser ? prevUnit : unit);
            }
        }

        return new ArrayList<>(hashMap.values());
    }
}
