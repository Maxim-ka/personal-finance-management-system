package ru.reschikov;

import java.io.*;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Scanner;
import ru.reschikov.autorisation.Authorization;
import ru.reschikov.autorisation.Users;
import ru.reschikov.data.Storage;
import ru.reschikov.data.StorageProvider;
import ru.reschikov.presentation.Controller;
import ru.reschikov.presentation.ControllerImpl;
import ru.reschikov.usecase.Service;
import ru.reschikov.usecase.ServiceImpl;

// TIP Для <b>запуска</b> кода нажмите <shortcut actionId="Run"/> или
// щелкните значок <icon src="AllIcons.Actions.Execute"/> в боковой области.
public class Main {

    public static final String PATTERN_OUT = "^[qQйЙ]$";
    private static final String PATTERN_HELP = "^[ПпgG]$";
    private static final String SEPARATOR = "\\s+";

    private static volatile String input = "";

    public static void main(String[] args) {
        Storage storage = new StorageProvider();
        Authorization authorization = new Users(storage);
        Service service = new ServiceImpl(storage);
        Controller controller = new ControllerImpl(authorization, service);
        Charset consoleCharset =
                System.console() != null ? System.console().charset() : Charset.defaultCharset();
        Scanner scanner = new Scanner(System.in, consoleCharset);

        Runtime.getRuntime()
                .addShutdownHook(
                        new Thread(
                                () -> {
                                    if (!input.matches(PATTERN_OUT) && controller.isWork()) {
                                        try {
                                            controller.close();
                                        } catch (Exception e) {
                                            System.err.println(e.getMessage());
                                        }
                                    }
                                }));

        try (controller) {
            System.out.printf(
                    "Для работы нужно авторизоваться.\nВведите команду: %s 'ваш логин' 'ваш пароль'",
                    Controller.AUTH);
            System.out.println();
            System.out.printf(
                    "Для регистрации, введите команду: %s 'ваш логин' 'ваш пароль'",
                    Controller.REG);
            System.out.println();
            do {
                System.out.println("Выход-Q, помощь-П");
                input = scanner.nextLine().trim();
                if (input.matches(PATTERN_OUT)) {
                    break;
                }
                if (input.matches(PATTERN_HELP)) {
                    Help.upload();
                } else {
                    String[] strings = input.split(SEPARATOR);
                    String answer = controller.take(strings);
                    if (answer != null) {
                        if (answer.startsWith(Controller.PRINT)) {
                            var strs = answer.split(Controller.SEPARATOR_COMMAND);
                            Print.out(strs[1], strs[2]);
                        } else {
                            System.out.println(answer);
                        }
                    }
                }
                System.out.println();
            } while (!input.matches(PATTERN_OUT));
        } catch (Exception e) {
            System.err.println(e.getMessage());
        }
        scanner.close();
        System.out.println("Завершение работы");
    }

    private static class Help {

        private static final String PATH_HELP = "help.txt";

        private static void upload() {
            InputStream is = Main.class.getClassLoader().getResourceAsStream(PATH_HELP);
            try (is) {
                if (is == null) {
                    System.out.println("Файл помощи отсутствует");
                    return;
                }
                try (BufferedReader reader =
                        new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                    reader.lines().forEach(System.out::println);
                }
            } catch (IOException e) {
                System.out.println(e.getMessage());
            }
        }
    }

    private static class Print {

        private static final Path PATH_REPORTS = Path.of("reports");

        private static void out(String file, String string) {
            Path path = PATH_REPORTS.resolve(file + ".txt");
            try (BufferedWriter writer = Files.newBufferedWriter(path)) {
                writer.write(string);
                writer.flush();
                System.out.printf("Файл %s записан", path);
                System.out.println();
            } catch (IOException e) {
                System.err.println(e.getMessage());
            }
        }
    }
}
