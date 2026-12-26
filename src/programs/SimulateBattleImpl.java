package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.PrintBattleLog;
import com.battle.heroes.army.programs.SimulateBattle;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

public class SimulateBattleImpl implements SimulateBattle {
    // The game replaces this field after constructing the implementation.
    private PrintBattleLog printBattleLog;

    public SimulateBattleImpl() {
        this((unit, target) -> System.out.println(unit.getName()
                + (target == null ? " skips the turn" : " attacks " + target.getName())));
    }

    public SimulateBattleImpl(PrintBattleLog printBattleLog) {
        this.printBattleLog = Objects.requireNonNull(printBattleLog);
    }

    @Override
    public void simulate(Army playerArmy, Army computerArmy) throws InterruptedException {
        while (true) {
            Turns player = new Turns(playerArmy);
            Turns computer = new Turns(computerArmy);
            if (!player.hasSurvivors() || !computer.hasSurvivors()) {
                return;
            }

            List<UnitState> playerBefore = player.state();
            List<UnitState> computerBefore = computer.state();
            while (true) {
                Unit playerUnit = player.next();
                if (playerUnit != null) {
                    attack(playerUnit);
                    if (!player.hasSurvivors() || !computer.hasSurvivors()) {
                        return;
                    }
                }
                Unit computerUnit = computer.next();
                if (playerUnit == null && computerUnit == null) {
                    break;
                }
                if (computerUnit != null) {
                    attack(computerUnit);
                    if (!player.hasSurvivors() || !computer.hasSurvivors()) {
                        return;
                    }
                }
            }
            if (playerBefore.equals(player.state()) && computerBefore.equals(computer.state())) {
                return;
            }
        }
    }

    private void attack(Unit unit) throws InterruptedException {
        if (Thread.interrupted()) {
            throw new InterruptedException();
        }
        printBattleLog.printBattleLog(unit, unit.getProgram().attack());
    }

    private static final class Turns {
        private final List<Unit> order;
        private int next;
        private int firstSurvivor;

        private Turns(Army army) {
            order = army.getUnits().stream()
                    .filter(Unit::isAlive)
                    .sorted(Comparator.comparingInt(Unit::getBaseAttack).reversed())
                    .toList();
        }

        private boolean hasSurvivors() {
            firstSurvivor = skipDead(firstSurvivor);
            return firstSurvivor < order.size();
        }

        private Unit next() {
            next = skipDead(next);
            return next < order.size() ? order.get(next++) : null;
        }

        private int skipDead(int index) {
            while (index < order.size() && !order.get(index).isAlive()) {
                index++;
            }
            return index;
        }

        private List<UnitState> state() {
            return order.stream().map(unit -> new UnitState(unit.isAlive(), unit.getHealth(),
                    unit.getxCoordinate(), unit.getyCoordinate())).toList();
        }
    }

    private record UnitState(boolean alive, int health, int x, int y) {
    }
}
