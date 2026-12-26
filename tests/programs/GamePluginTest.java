package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.GeneratePreset;
import com.battle.heroes.army.programs.PrintBattleLog;
import com.battle.heroes.army.programs.SimulateBattle;
import com.battle.heroes.army.programs.SuitableForAttackUnitsFinder;
import com.battle.heroes.army.programs.UnitTargetPathFinder;
import com.battle.heroes.army.programs.computer.ComputerSwordsmanProgram;
import com.battle.heroes.army.programs.user.UserSwordsmanProgram;
import com.battle.heroes.util.GameSpeedUtil;

import java.util.ArrayList;
import java.util.List;

public class GamePluginTest {
    public static void main(String[] args) throws Exception {
        Class<?> loader = Class.forName("com.battle.heroes.loader.ClassLoader");
        GeneratePreset generate = (GeneratePreset) load(loader, "getGeneratePreset");
        SuitableForAttackUnitsFinder targets =
                (SuitableForAttackUnitsFinder) load(loader, "getSuitableForAttackUnitsFinder");
        UnitTargetPathFinder path = (UnitTargetPathFinder) load(loader, "getUnitTargetPathFinder");
        SimulateBattle simulation = (SimulateBattle) load(loader, "getSimulateBattle");

        AlgorithmsTest.preset(generate);
        AlgorithmsTest.targets(targets);
        AlgorithmsTest.paths(path);

        List<String> log = new ArrayList<>();
        var field = simulation.getClass().getDeclaredField("printBattleLog");
        field.setAccessible(true);
        field.set(simulation, (PrintBattleLog) (attacker, target) -> log.add(attacker.getName()));
        AlgorithmsTest.turns(simulation, log);

        Unit player = AlgorithmsTest.unit("player", 24, 10, 4, 4, 40);
        Unit computerTemplate = AlgorithmsTest.unit("Swordsman", 0, 0, 4, 4, 40);
        Army computers = generate.generate(List.of(computerTemplate), 40);
        Army players = new Army(List.of(player));
        Unit computer = computers.getUnits().get(0);
        GameSpeedUtil speed = new GameSpeedUtil(0);
        player.setProgram(new UserSwordsmanProgram(player, players, computers, speed, targets, path));
        computer.setProgram(new ComputerSwordsmanProgram(computer, computers, players, speed, targets, path));
        log.clear();
        simulation.simulate(players, computers);
        AlgorithmsTest.check(!computer.isAlive() && player.isAlive() && log.equals(List.of("player")),
                "Original melee program finds a target, follows the route and finishes the battle");

        System.out.println("Game plugin loading, logger injection and original melee battle passed.");
    }

    private static Object load(Class<?> loader, String method) throws Exception {
        Object implementation = loader.getMethod(method).invoke(null);
        AlgorithmsTest.check(implementation != null
                && implementation.getClass().getClassLoader() != GamePluginTest.class.getClassLoader(),
                method + " loads an implementation from the plugin JAR");
        return implementation;
    }
}
