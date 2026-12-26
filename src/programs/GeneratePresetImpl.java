package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.GeneratePreset;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class GeneratePresetImpl implements GeneratePreset {
    private static final int TYPE_LIMIT = 11;
    private static final int HEIGHT = 21;
    private static final int DEPLOYMENT_CELLS = 3 * HEIGHT;

    private static final Comparator<Unit> EFFICIENCY = (first, second) -> {
        int attack = Long.compare((long) second.getBaseAttack() * first.getCost(),
                (long) first.getBaseAttack() * second.getCost());
        if (attack != 0) {
            return attack;
        }
        return Long.compare((long) second.getHealth() * first.getCost(),
                (long) first.getHealth() * second.getCost());
    };

    @Override
    public Army generate(List<Unit> unitList, int maxPoints) {
        List<Unit> templates = new ArrayList<>();
        for (Unit unit : unitList) {
            if (unit.getCost() > 0) {
                templates.add(unit);
            }
        }
        templates.sort(EFFICIENCY);

        List<Unit> units = new ArrayList<>();
        Set<String> selectedTypes = new HashSet<>();
        int remaining = Math.max(0, maxPoints);
        int back = 0;
        int front = DEPLOYMENT_CELLS - 1;

        for (Unit template : templates) {
            if (!selectedTypes.add(template.getUnitType())) {
                continue;
            }

            int count = Math.min(TYPE_LIMIT, remaining / template.getCost());
            count = Math.min(count, front - back + 1);
            boolean ranged = "Ranged combat".equals(template.getAttackType());
            for (int number = 1; number <= count; number++) {
                int cell = ranged ? back++ : front--;
                units.add(new Unit(template.getUnitType() + " " + number, template.getUnitType(),
                        template.getHealth(), template.getBaseAttack(), template.getCost(),
                        template.getAttackType(), new HashMap<>(template.getAttackBonuses()),
                        new HashMap<>(template.getDefenceBonuses()), cell / HEIGHT, cell % HEIGHT));
            }
            remaining -= count * template.getCost();
        }

        Army army = new Army(units);
        army.setPoints(Math.max(0, maxPoints) - remaining);
        return army;
    }
}
