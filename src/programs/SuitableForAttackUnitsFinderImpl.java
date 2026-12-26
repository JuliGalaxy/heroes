package programs;

import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.SuitableForAttackUnitsFinder;

import java.util.ArrayList;
import java.util.List;

public class SuitableForAttackUnitsFinderImpl implements SuitableForAttackUnitsFinder {
    private static final int HEIGHT = 21;

    @Override
    public List<Unit> getSuitableUnits(List<List<Unit>> unitsByRow, boolean isLeftArmyTarget) {
        // The game groups the input by x. Units on the same attack line share y.
        Unit[] frontByY = new Unit[HEIGHT];
        for (List<Unit> column : unitsByRow) {
            for (Unit candidate : column) {
                if (!candidate.isAlive()) {
                    continue;
                }
                int y = candidate.getyCoordinate();
                Unit front = frontByY[y];
                int x = candidate.getxCoordinate();
                if (front == null || (isLeftArmyTarget ? x > front.getxCoordinate()
                        : x < front.getxCoordinate())) {
                    frontByY[y] = candidate;
                }
            }
        }

        List<Unit> suitable = new ArrayList<>();
        for (Unit front : frontByY) {
            if (front != null) {
                suitable.add(front);
            }
        }
        return suitable;
    }
}
