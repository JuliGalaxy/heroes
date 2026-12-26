package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.Edge;
import com.battle.heroes.army.programs.GeneratePreset;
import com.battle.heroes.army.programs.Program;
import com.battle.heroes.army.programs.SimulateBattle;
import com.battle.heroes.army.programs.SuitableForAttackUnitsFinder;
import com.battle.heroes.army.programs.UnitTargetPathFinder;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.function.Supplier;

public class AlgorithmsTest {
    public static void main(String[] args) throws Exception {
        GeneratePreset generate = new GeneratePresetImpl();
        SuitableForAttackUnitsFinder findTargets = new SuitableForAttackUnitsFinderImpl();
        UnitTargetPathFinder findPath = new UnitTargetPathFinderImpl();
        preset(generate);
        targets(findTargets);
        paths(findPath);
        List<String> log = new ArrayList<>();
        SimulateBattle simulation = new SimulateBattleImpl((attacker, target) -> log.add(attacker.getName()));
        turns(simulation, log);
        noProgress(simulation, log);
        simultaneousDeaths(simulation, log);
        largeBattle(simulation, log);
        System.out.println("All algorithm checks passed.");
    }

    static void preset(GeneratePreset generator) {
        Unit betterHealth = unit("Knight", 0, 0, 30, 5, 50);
        Unit cheaper = unit("Archer", 0, 0, 10, 2, 20);
        Army first = generator.generate(List.of(cheaper, betterHealth), 75);
        check(first.getPoints() == 70, "Tie is decided by health-to-cost with remainder spent");
        check(first.getUnits().get(0).getUnitType().equals("Knight"), "Health-to-cost tie break");
        Army priority = generator.generate(List.of(betterHealth, unit("Pikeman", 0, 0, 1, 4, 25)), 50);
        check(priority.getUnits().stream().allMatch(unit -> unit.getUnitType().equals("Pikeman")),
                "Attack-to-cost takes priority over health-to-cost");
        Army capped = generator.generate(List.of(cheaper, betterHealth, cheaper), 1500);
        List<Unit> units = capped.getUnits();
        check(capped.getPoints() == 770 && units.size() == 22, "Type cap, including duplicate templates");
        check(units.stream().map(Unit::getName).distinct().count() == 22, "Unique names");
        check(units.stream().map(unit -> unit.getxCoordinate() * 21 + unit.getyCoordinate()).distinct().count() == 22,
                "Unique legal starting cells");
        check(units.stream().allMatch(unit -> unit != cheaper && unit != betterHealth && unit.isAlive()
                && unit.getxCoordinate() >= 0 && unit.getxCoordinate() <= 2
                && unit.getyCoordinate() >= 0 && unit.getyCoordinate() < 21), "Fresh units in deployment zone");
        check(generator.generate(List.of(cheaper), 0).getUnits().isEmpty(), "Zero budget");
    }

    static void targets(SuitableForAttackUnitsFinder finder) {
        Unit first = unit("first", 0, 8, 1, 1, 1);
        Unit second = unit("second", 1, 8, 1, 1, 1);
        Unit dead = unit("dead", 2, 8, 1, 1, 1);
        Unit alone = unit("alone", 2, 9, 1, 1, 1);
        dead.setAlive(false);
        check(finder.getSuitableUnits(List.of(List.of(first), List.of(second), List.of(dead, alone)), true)
                .equals(List.of(second, alone)), "Left flank, including a dead blocker");
        first.setxCoordinate(24);
        second.setxCoordinate(26);
        check(finder.getSuitableUnits(List.of(List.of(second), List.of(), List.of(first)), false)
                .equals(List.of(first)), "Right flank with unsorted columns");
        check(finder.getSuitableUnits(List.of(List.of(dead), List.of()), true).isEmpty(), "No live targets");
    }

    static void paths(UnitTargetPathFinder finder) {
        Unit start = unit("start", 0, 0, 1, 1, 1);
        Unit goal = unit("goal", 2, 2, 1, 1, 1);
        Unit middle = unit("obstacle", 1, 1, 1, 1, 1);
        List<Edge> path = finder.getTargetPath(start, goal, List.of(start, middle, goal));
        check(path.size() == 4 && coords(path.get(0), 0, 0) && coords(path.get(3), 2, 2)
                && path.stream().noneMatch(edge -> coords(edge, 1, 1)), "Shortest detour with endpoints");
        Unit right = unit("right", 1, 0, 1, 1, 1);
        Unit below = unit("below", 0, 1, 1, 1, 1);
        check(finder.getTargetPath(start, goal, List.of(middle, right, below)).isEmpty(), "No route");
        middle.setAlive(false);
        path = finder.getTargetPath(start, goal, List.of(middle));
        check(path.size() == 3 && coords(path.get(1), 1, 1), "Diagonal over the free cell");
        check(finder.getTargetPath(goal, goal, List.of(goal)).size() == 1, "Start equals goal");
    }

    static void turns(SimulateBattle simulation, List<String> log) throws InterruptedException {
        log.clear();
        Unit p1 = unit("P1", 0, 0, 4, 8, 1);
        Unit p2 = unit("P2", 0, 1, 4, 5, 1);
        Unit p3 = unit("P3", 0, 2, 4, 2, 1);
        Unit c1 = unit("C1", 24, 0, 1, 9, 1);
        Unit c2 = unit("C2", 24, 1, 3, 7, 1);
        program(p1, () -> {
            Unit target = c1.isAlive() ? c1 : c2;
            target.setHealth(target.getHealth() - 1);
            target.setAlive(target.getHealth() > 0);
            return target;
        });
        program(p2, () -> null);
        program(p3, () -> {
            c2.setHealth(Math.max(1, c2.getHealth() - 1));
            return c2;
        });
        program(c2, () -> p1);
        simulation.simulate(new Army(List.of(p3, p2, p1)), new Army(List.of(c2, c1)));
        check(log.equals(List.of("P1", "C2", "P2", "P3", "P1", "C2", "P2", "P3", "P1")),
                "Alternating turns, skipped dead unit, unused turns, new round and immediate finish");
    }

    private static void noProgress(SimulateBattle simulation, List<String> log) throws InterruptedException {
        log.clear();
        Unit player = unit("player", 0, 0, 1, 1, 1);
        Unit computer = unit("computer", 24, 0, 1, 1, 1);
        program(player, () -> null);
        program(computer, () -> null);
        simulation.simulate(new Army(List.of(player)), new Army(List.of(computer)));
        check(log.equals(List.of("player", "computer")), "A full round without progress ends the battle");
        simulation.simulate(new Army(List.of()), new Army(List.of(computer)));
        check(log.size() == 2, "An empty army ends immediately");
    }

    private static void simultaneousDeaths(SimulateBattle simulation, List<String> log)
            throws InterruptedException {
        log.clear();
        Unit player = unit("player", 0, 0, 1, 1, 1);
        Unit first = unit("first", 24, 0, 1, 1, 1);
        Unit second = unit("second", 24, 1, 1, 1, 1);
        program(player, () -> {
            player.setAlive(false);
            first.setAlive(false);
            second.setAlive(false);
            return first;
        });
        simulation.simulate(new Army(List.of(player)), new Army(List.of(first, second)));
        check(log.equals(List.of("player")), "Simultaneous deaths end battle before the next turn");
    }

    private static void largeBattle(SimulateBattle simulation, List<String> log) throws InterruptedException {
        log.clear();
        List<Unit> players = new ArrayList<>();
        List<Unit> computers = new ArrayList<>();
        for (int i = 0; i < 2_000; i++) {
            Unit player = unit("p" + i, 0, 0, 1, i, 1);
            Unit computer = unit("c" + i, 24, 0, 1, i, 1);
            program(player, () -> {
                computer.setAlive(false);
                return computer;
            });
            program(computer, () -> null);
            players.add(player);
            computers.add(computer);
        }
        simulation.simulate(new Army(players), new Army(computers));
        check(log.size() == 3_999 && log.get(0).equals("p1999") && log.get(3998).equals("p0"),
                "Large battle with monotonic removal from the turn order");
    }

    static Unit unit(String name, int x, int y, int health, int attack, int cost) {
        String mode = name.equals("Archer") ? "Ranged combat" : "Close combat";
        return new Unit(name, name, health, attack, cost, mode, new HashMap<>(), new HashMap<>(), x, y);
    }

    private static void program(Unit unit, Supplier<Unit> attack) {
        unit.setProgram(new Program(unit, null, null, null) {
            @Override
            public Unit attack() {
                return attack.get();
            }
        });
    }

    private static boolean coords(Edge edge, int x, int y) {
        return edge.getX() == x && edge.getY() == y;
    }

    static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
