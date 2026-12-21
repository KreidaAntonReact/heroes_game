package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.PrintBattleLog;
import com.battle.heroes.army.programs.SimulateBattle;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

public class SimulateBattleImpl implements SimulateBattle {
    private PrintBattleLog printBattleLog;

    @Override
    public void simulate(Army playerArmy, Army computerArmy) throws InterruptedException {
        int countLiveUnitPlayer = countAliveUnits(playerArmy);
        int countLiveUnitComputer = countAliveUnits(computerArmy);

        while (countLiveUnitPlayer > 0 && countLiveUnitComputer > 0) {
            List<Unit> listUnitPlayer = sortedAliveUnits(playerArmy);
            List<Unit> listUnitComputer = sortedAliveUnits(computerArmy);

            int nextIndexPlayer = 0;
            int nextIndexComputer = 0;

            while (nextIndexPlayer < listUnitPlayer.size() || nextIndexComputer < listUnitComputer.size()) {
                nextIndexComputer = skipDeadUnits(listUnitComputer, nextIndexComputer);

                if (nextIndexComputer < listUnitComputer.size()) {
                    Unit currentUnitComputer = listUnitComputer.get(nextIndexComputer);
                    nextIndexComputer++;

                    if (attackAndCheckKill(currentUnitComputer)) {
                        countLiveUnitPlayer--;

                        if (countLiveUnitPlayer == 0) {
                            return;
                        }
                    }
                }

                nextIndexPlayer = skipDeadUnits(listUnitPlayer, nextIndexPlayer);

                if (nextIndexPlayer < listUnitPlayer.size()) {
                    Unit currentUnitPlayer = listUnitPlayer.get(nextIndexPlayer);
                    nextIndexPlayer++;

                    if (attackAndCheckKill(currentUnitPlayer)) {
                        countLiveUnitComputer--;

                        if (countLiveUnitComputer == 0) {
                            return;
                        }
                    }
                }
            }
        }
    }

    private int skipDeadUnits(List<Unit> queue, int index) {
        while (index < queue.size() && !queue.get(index).isAlive()) {
            index++;
        }
        return index;
    }

    private boolean attackAndCheckKill(Unit attacker) throws InterruptedException {
        Unit target = attacker.getProgram().attack();

        if (Objects.isNull(target)) {
            return false;
        }

        printBattleLog.printBattleLog(attacker, target);

        return !target.isAlive();
    }

    private int countAliveUnits(Army army) {
        return (int) army.getUnits()
                .stream()
                .filter(Unit::isAlive)
                .count();
    }

    private List<Unit> sortedAliveUnits(Army army) {
        return army.getUnits()
                .stream()
                .filter(Unit::isAlive)
                .sorted(Comparator.comparingInt(Unit::getBaseAttack).reversed())
                .toList();
    }
}
