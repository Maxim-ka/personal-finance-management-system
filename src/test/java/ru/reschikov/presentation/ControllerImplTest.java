package ru.reschikov.presentation;

import static org.junit.jupiter.api.Assertions.*;
import static ru.reschikov.presentation.Controller.*;

import org.junit.jupiter.api.*;
import org.mockito.Mockito;
import ru.reschikov.autorisation.Users;
import ru.reschikov.data.Storage;
import ru.reschikov.usecase.ServiceImpl;

@TestMethodOrder(MethodOrderer.DisplayName.class)
class ControllerImplTest {

    public static final String IVAN = "ivan";
    public static final String PASSWORD = "1234";
    public static final String SCALARY = "Зарплата";
    public static final String FOOD = "Еда";
    public static final String TRANSPORT = "Транспорт";
    public static final String AMOUNT_2000 = "2000";
    public static final String CAFE = "Кафе";
    public static final String AMOUNT_1000 = "1000";
    private static Controller controller;

    @BeforeEach
    void setUp() {
        Storage storage = Mockito.mock(Storage.class);
        controller = new ControllerImpl(new Users(storage), new ServiceImpl(storage));
    }

    @Test
    @DisplayName("1. Регистрация, авторизация и защита от неавторизованного доступа")
    void authAndRegistrationWorkflow() {
        String answer;

        answer = controller.take(new String[] {""});
        assertTrue(answer.contains("Введена пустая команда"));

        answer = controller.take(new String[] {" "});
        assertTrue(answer.contains("Введена пустая команда"));

        answer = controller.take(new String[] {BALANCE});
        assertTrue(answer.contains("Вы не авторизованны"));

        answer = controller.take(new String[] {"wqnq ", ""});
        assertTrue(answer.contains("Непонятная команда"));

        answer = controller.take(new String[] {AUTH});
        assertTrue(answer.contains("проверьте правильность команды"));

        answer = controller.take(new String[] {AUTH, IVAN, PASSWORD});
        assertTrue(answer.contains("Вы не зарегистрированы"));

        answer = controller.take(new String[] {DEL, IVAN, PASSWORD});
        assertTrue(answer.contains("Вы не авторизованы. Для удаления аккаунта войдите в аккаунт"));

        // Успешная регистрация
        assertEquals("Вы зарегистрированы", controller.take(new String[] {REG, IVAN, PASSWORD}));

        // Повторная регистрация с тем же логином
        assertEquals("Вы уже авторизованы", controller.take(new String[] {REG, IVAN, PASSWORD}));

        // Повторная регистрация с тем же логином c неверным паролем
        answer = "Вы пытаетесь зарегистрироваться,в авторизованном аккаунте. Выход из авторизации";
        assertEquals(answer, controller.take(new String[] {REG, IVAN, "21654"}));

        // авторизация с неверным паролем
        assertEquals("Пароль не совпадает", controller.take(new String[] {AUTH, IVAN, "1564120"}));

        // авторизация с неверным логином
        answer = "Вы не зарегистрированы.\nВведите строкой: reg логин и пароль";
        assertEquals(answer, controller.take(new String[] {AUTH, "ivand", PASSWORD}));

        // Успешная авторизация
        assertEquals("Вы авторизовались", controller.take(new String[] {AUTH, IVAN, PASSWORD}));

        // Повторная авторизация тем же пользователем
        assertEquals("Вы уже авторизованы", controller.take(new String[] {AUTH, IVAN, PASSWORD}));
    }

    @Test
    @DisplayName("2. Управление категориями, лимитами бюджета и учет финансов")
    void categoriesBudgetAndTransactionsWorkflow() {
        checkAuthorization();
        // Создание категорий дохода и расхода
        assertEquals(
                "Вы создали категорию " + SCALARY,
                controller.take(new String[] {CREATE, SCALARY, "доход"}));
        assertEquals(
                "Вы создали категорию " + FOOD,
                controller.take(new String[] {CREATE, FOOD, "расход", "0", "5000"}));
        assertEquals(
                "Вы создали категорию " + TRANSPORT,
                controller.take(new String[] {CREATE, TRANSPORT, "расход"}));

        // Запрет установки бюджета на категорию дохода
        assertEquals(
                "В категориях дохода не устанавливается бюджет",
                controller.take(new String[] {CREATE, "Премия", "доход", "0", AMOUNT_1000}));
        assertEquals(
                "Проверьте название категории для установки бюджета.\nБюджет устанавливается в расходные категории  "
                        + SCALARY,
                controller.take(new String[] {LIMIT, SCALARY, AMOUNT_1000}));

        // Установка бюджета на существующую расходную категорию
        assertEquals(
                "В категории " + TRANSPORT + " установлен бюджет " + AMOUNT_2000,
                controller.take(new String[] {LIMIT, TRANSPORT, AMOUNT_2000}));

        // Пополнение дохода
        assertEquals(
                "Операция выполнена успешно",
                controller.take(new String[] {SET, SCALARY, "доход", "20000"}));

        // Расходы в пределах лимита
        assertEquals(
                "Операция выполнена успешно",
                controller.take(new String[] {SET, FOOD, "расход", "1500"}));
        assertEquals(
                "Операция выполнена успешно",
                controller.take(new String[] {SET, TRANSPORT, "расход", "500"}));

        // Проверка общего баланса
        String balance = controller.take(new String[] {BALANCE});
        assertAll(
                () -> assertTrue(balance.contains("Общий доход 20000")),
                () -> assertTrue(balance.contains("Доходы по категориям:")),
                () -> assertTrue(balance.contains(SCALARY + ": 20000")),
                () -> assertTrue(balance.contains("Общий расход 2000")),
                () -> assertTrue(balance.contains("Расходы по категориям:")),
                () -> assertTrue(balance.contains(FOOD + ": 1500")),
                () -> assertTrue(balance.contains(TRANSPORT + ": 500")),
                () -> assertTrue(balance.contains("Общий баланс: 18000")));

        // Проверка отчета по бюджету
        String budget = controller.take(new String[] {BUDGET});
        assertAll(
                () ->
                        assertTrue(
                                budget.contains(
                                        FOOD
                                                + ": расходы 1500, лимит 5000, оставшийся бюджет 3500")),
                () ->
                        assertTrue(
                                budget.contains(
                                        TRANSPORT
                                                + ": расходы 500, лимит 2000, оставшийся бюджет 1500")),
                () -> assertTrue(budget.contains("Оставшийся общий бюджет: 5000")));
    }

    @Test
    @DisplayName(
            "3. Предупреждения о бюджете (Caution) и отклонение при нехватке средств (Empty/Overrun)")
    void budgetCautionAndOverrunWorkflow() {
        checkAuthorization();

        // Попытка расхода при нулевом балансе -> Empty
        controller.take(new String[] {CREATE, CAFE, "расход"});
        assertTrue(
                controller
                        .take(new String[] {SET, CAFE, "расход", "200"})
                        .contains("Операция отклонена. Нулевой баланс"));

        // Пополняем доход на 1000
        controller.take(new String[] {CREATE, "Фриланс", "доход"});
        controller.take(new String[] {SET, "Фриланс", "доход", AMOUNT_1000});

        // лимит на кафе 1000
        assertEquals(
                "В категории " + CAFE + " установлен бюджет " + AMOUNT_1000,
                controller.take(new String[] {LIMIT, CAFE, AMOUNT_1000}));

        // Тратим 850 из лимита 1000 -> должно сработать предупреждение Caution
        assertTrue(
                controller
                        .take(new String[] {SET, CAFE, "расход", "850"})
                        .contains("В категории " + CAFE + " остаток бюджета"));

        // Попытка потратить больше, чем осталось на общем балансе (осталось 150, тратим 300) ->
        // Overrun
        assertTrue(
                controller
                        .take(new String[] {SET, CAFE, "расход", "300"})
                        .contains("Превышение расходов над доходами"));
    }

    @Test
    @DisplayName("4. Выборка категорий (SELECT), история операций (OPERATIONS) и печать (PRINT)")
    void selectOperationsAndPrintWorkflow() {
        checkAuthorization();

        controller.take(new String[] {CREATE, SCALARY, "доход"});
        controller.take(new String[] {CREATE, CAFE, "расход", "0", "3000"});
        controller.take(new String[] {SET, SCALARY, "доход", "5000"});
        controller.take(new String[] {SET, CAFE, "расход", "800"});

        // SELECT по существующей и несуществующей категории
        String select = controller.take(new String[] {SELECT, "Кино", CAFE});
        assertAll(
                () -> assertTrue(select.contains(CAFE + "=800 лимит 3000 оставшийся бюджет 2200")),
                () -> assertTrue(select.contains("Не найденные категории:")),
                () -> assertTrue(select.contains("Кино")));

        // OPERATIONS по типу операции
        String operationsIncome = controller.take(new String[] {OPERATIONS, "доход"});
        assertTrue(operationsIncome.contains("тип: доход"));
        assertTrue(operationsIncome.contains("назначение: " + SCALARY));
        assertTrue(operationsIncome.contains("сумма: 5000"));

        // OPERATIONS SELECT по конкретной категории
        String operationsSelect = controller.take(new String[] {OPERATIONS, SELECT, CAFE, "Кино"});
        assertTrue(operationsSelect.contains("тип: расход"));
        assertTrue(operationsSelect.contains("назначение: " + CAFE));
        assertTrue(operationsSelect.contains("сумма: 800"));
        assertTrue(operationsSelect.contains("Не найденные категории:"));
        assertTrue(operationsSelect.contains("Кино"));

        // Команда PRINT
        String printBalance = controller.take(new String[] {PRINT, BALANCE});
        assertTrue(
                printBalance.startsWith(
                        PRINT + SEPARATOR_COMMAND + IVAN + "_" + BALANCE + SEPARATOR_COMMAND));
        assertTrue(printBalance.contains("Общий доход 5000"));
        assertTrue(printBalance.contains("Доходы по категориям:"));
        assertTrue(printBalance.contains(SCALARY + ": 5000"));
        assertTrue(printBalance.contains("Расходы по категориям:"));
        assertTrue(printBalance.contains(CAFE + ": 800"));
        assertTrue(printBalance.contains("Общий баланс: 4200"));
    }

    @Test
    @DisplayName("5. Переводы между пользователями (TRANSFER)")
    void transferBetweenUsersWorkflow() {
        checkAuthorization();
        String string =
                "Вы пытаетесь зарегистрироваться,в авторизованном аккаунте. Выход из авторизации";
        assertEquals(string, controller.take(new String[] {REG, "Maxim", "123"}));
        assertEquals("Вы зарегистрированы", controller.take(new String[] {REG, "Maxim", "123"}));

        controller.take(new String[] {CREATE, "Депозит", "доход"});

        // Попытка перевода несуществующему пользователю
        assertEquals(
                "Нет такого получателя Vasya",
                controller.take(new String[] {TRANSFER, "Vasya", "500"}));
        assertEquals(
                "Операция отклонена. Нулевой баланс\n",
                controller.take(new String[] {TRANSFER, IVAN, "500"}));

        controller.take(new String[] {SET, "Депозит", "доход", "10000"});

        // Успешный перевод
        assertEquals(
                "Операция выполнена успешно",
                controller.take(new String[] {TRANSFER, IVAN, "3500"}));

        // Проверяем баланс отправителя
        String sender = controller.take(new String[] {BALANCE});
        assertTrue(sender.contains("Общий доход 10000"));
        assertTrue(sender.contains("Доходы по категориям:"));
        assertTrue(sender.contains("Депозит: 10000"));
        assertTrue(sender.contains("Общий расход 3500"));
        assertTrue(sender.contains("Общий баланс: 6500"));

        // Переключаемся на получателя и проверяем зачисление
        string = "Вы пытаетесь авторизоваться, в авторизованном аккаунте. Выход из авторизации";
        assertEquals(string, controller.take(new String[] {AUTH, IVAN, PASSWORD}));
        assertEquals("Вы авторизовались", controller.take(new String[] {AUTH, IVAN, PASSWORD}));

        String receiverBalance = controller.take(new String[] {BALANCE});
        assertTrue(receiverBalance.contains("Общий доход 3500"));
        assertTrue(receiverBalance.contains("Общий баланс: 3500"));

        // Проверяем историю входящих операций у получателя
        String receiverOps = controller.take(new String[] {OPERATIONS, "доход"});
        assertTrue(receiverOps.contains("тип: доход"));
        assertTrue(receiverOps.contains("назначение:"));
        assertTrue(receiverOps.contains("отправитель: Maxim"));
        assertTrue(receiverOps.contains("сумма: 3500"));
    }

    @Test
    @DisplayName("6. Создание категорий с начальной суммой, операции без категории и Notice")
    void advancedCategoriesAndTransactionsWorkflow() {
        checkAuthorization();

        // Создание категории с 4 аргументами (указана начальная сумма)
        assertEquals(
                "Вы создали категорию Бонус",
                controller.take(new String[] {CREATE, "Бонус", "доход", "1500"}));

        // Операция SET с 3 аргументами (без указания категории -> пустое назначение)
        assertEquals(
                "Операция выполнена успешно", controller.take(new String[] {SET, "доход", "3500"}));

        // Попытка расхода в несуществующую категорию -> Notice
        String noticeResult = controller.take(new String[] {SET, "ЖКХ", "расход", "500"});
        assertTrue(
                noticeResult.contains(
                        "Проверьте правильность категории ЖКХ и тип. Операция отклонена"));

        // Проверка баланса (1500 начальная сумма в Бонус + 3500 без категории = 5000)
        String balance = controller.take(new String[] {BALANCE});
        assertTrue(balance.contains("Общий доход 5000"));
        assertTrue(balance.contains("Доходы по категориям:"));
        assertTrue(balance.contains("Бонус: 1500"));
        assertTrue(balance.contains("Общий расход 0"));
        assertTrue(balance.contains("Общий баланс: 5000"));

        // Запрос бюджета при отсутствии расходных категорий
        assertEquals("Категорий расходов не найдено", controller.take(new String[] {BUDGET}));

        // SELECT по несуществующим категориям
        assertEquals(
                "Заданных категорий не найдено. Проверьте правильность ввода",
                controller.take(new String[] {SELECT, "ЖКХ"}));
    }

    @Test
    @DisplayName("7. Команда PRINT для бюджета и выборки категорий")
    void printBudgetAndSelectWorkflow() {
        checkAuthorization();

        controller.take(new String[] {CREATE, SCALARY, "доход", "10000"});
        controller.take(new String[] {CREATE, FOOD, "расход", "1000", "4000"});

        // PRINT BUDGET
        String printBudget = controller.take(new String[] {PRINT, BUDGET});
        assertTrue(
                printBudget.startsWith(
                        PRINT + SEPARATOR_COMMAND + IVAN + "_" + BUDGET + SEPARATOR_COMMAND));
        assertTrue(printBudget.contains("Бюджет по категориям:"));
        assertTrue(
                printBudget.contains(FOOD + ": расходы 1000, лимит 4000, оставшийся бюджет 3000"));

        // PRINT SELECT (проверка вывода сразу по доходам и расходам)
        String printSelect = controller.take(new String[] {PRINT, SELECT, SCALARY, FOOD});
        assertTrue(
                printSelect.startsWith(
                        PRINT + SEPARATOR_COMMAND + IVAN + "_" + SELECT + SEPARATOR_COMMAND));
        assertTrue(printSelect.contains("Доходы по категориям:"));
        assertTrue(printSelect.contains(SCALARY + "=10000"));
        assertTrue(printSelect.contains("Общий доход по категориям 10000"));
        assertTrue(printSelect.contains("Расходы по категориям:"));
        assertTrue(printSelect.contains(FOOD + "=1000 лимит 4000 оставшийся бюджет 3000"));
        assertTrue(printSelect.contains("Общий расход по категориям 1000"));

        // Неверная подкоманда PRINT
        assertEquals("Неверная команда " + PRINT, controller.take(new String[] {PRINT, SET}));
    }

    @Test
    @DisplayName("8. Валидация ввода: неполные команды, неверное число аргументов и формат суммы")
    void validationAndEdgeCasesWorkflow() {

        assertEquals("Введена пустая команда", controller.take(new String[] {}));
        assertEquals("Неполная команда", controller.take(new String[] {PRINT}));
        assertEquals("Неполная команда", controller.take(new String[] {OPERATIONS}));

        checkAuthorization();

        assertEquals(
                "проверьте правильность команды, помощь -П",
                controller.take(new String[] {BALANCE, "Доходов"}));

        assertEquals(
                "Количество аргументов команды " + SET + " 2 или 3",
                controller.take(new String[] {SET, "один"}));
        assertEquals(
                "Количество аргументов команды " + CREATE + " 3,4 или 5",
                controller.take(new String[] {CREATE, "один"}));

        // Ошибки формата суммы и типа операции
        assertEquals("Ошибка в сумме -100", controller.take(new String[] {SET, "доход", "-100"}));
        assertEquals("Ошибка в сумме 10,99", controller.take(new String[] {SET, "доход", "10,99"}));
        assertEquals(
                "Ошибка в сумме 10.999", controller.take(new String[] {SET, "доход", "10.999"}));
        assertEquals("Ошибка в сумме 5abc", controller.take(new String[] {SET, "доход", "5abc"}));
        assertEquals(
                "Неопределенный тип операции кредит",
                controller.take(new String[] {SET, "кредит", "100"}));
    }

    @Test
    @DisplayName("9. Удаление аккаунта (DEL) и завершение работы (close)")
    void deleteAccountAndCloseWorkflow() throws Exception {
        checkAuthorization();

        // Попытка удалить аккаунт с неверным паролем
        assertEquals("Пароль не совпадает", controller.take(new String[] {DEL, IVAN, "98416"}));

        // Попытка удалить чужой/несуществующий аккаунт -> принудительный выход из системы
        assertEquals(
                "Выход из авторизации. Вы не авторизованы.",
                controller.take(new String[] {DEL, "Vasya", PASSWORD}));

        // Повторно входим и успешно удаляем свой аккаунт
        assertEquals("Вы авторизовались", controller.take(new String[] {AUTH, IVAN, PASSWORD}));
        assertEquals("Вы удалили аккаунт", controller.take(new String[] {DEL, IVAN, PASSWORD}));

        // Проверяем, что аккаунт действительно удален
        assertTrue(
                controller
                        .take(new String[] {AUTH, IVAN, PASSWORD})
                        .contains("Вы не зарегистрированы"));

        // Проверка состояния работы контроллера и метода close()
        assertTrue(controller.isWork());
        controller.close();
        assertFalse(controller.isWork());
    }

    private void checkAuthorization() {
        assertEquals("Вы зарегистрированы", controller.take(new String[] {REG, IVAN, PASSWORD}));
        assertEquals("Вы уже авторизованы", controller.take(new String[] {AUTH, IVAN, PASSWORD}));
    }
}
