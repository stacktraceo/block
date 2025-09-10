package ru.vtb.rtls.ppsa.block.service.api.exception;

import ru.vtb.rtls.ppsa.block.service.api.utils.ErrorCode;

public final class CustomBusinessError {
  //1xx
  public static final ErrorCode E105 = new ErrorCode(105, "Тип регистра не найден.");
  public static final ErrorCode E122 = new ErrorCode(122, "Расширение экземпляра продукта не найдено.");

  //4xx
  public static final ErrorCode E404 = new ErrorCode(404, "Не передан тег");
  public static final ErrorCode E432 = new ErrorCode(432, "Найдено два или более открытых регистров.");
  public static final ErrorCode E415 = new ErrorCode(415, "Некорректное направление операции.");
  public static final ErrorCode E441 = new ErrorCode(441, "Не передан(ы) тег(и).");
  public static final ErrorCode E456 = new ErrorCode(456, "Необходимо передать priority");
  public static final ErrorCode E463 = new ErrorCode(463,
      "Подготовка к валютному взысканию не может быть выполнена для экземпляра продукта в валюте RUB");

  //8xx
  public static final ErrorCode E800 = new ErrorCode(800, "Не пройден форматно-логический контроль (ФЛК)");

  //9xx
  public static final ErrorCode E901 = new ErrorCode(901, "В запросе указан некорректный тип блокировки");
  public static final ErrorCode E902 = new ErrorCode(902, "В запросе указано некорректное значение класса блокировки");
  public static final ErrorCode E903 = new ErrorCode(903, "Блокировка с [id] уже существует в системе");
  public static final ErrorCode E904 = new ErrorCode(904, "Блокировка с [id] не найдена");
  public static final ErrorCode E905 = new ErrorCode(905, "Блокировка закрыта");
  public static final ErrorCode E906 = new ErrorCode(906, "Отсутствует изменение в сумме блокировки");
  public static final ErrorCode E907 = new ErrorCode(907, "Уменьшение суммы блокировки на указанное значение невозможно");
  public static final ErrorCode E909 = new ErrorCode(909, "Найдено более одной блокировки.");
  public static final ErrorCode E912 = new ErrorCode(912, "Блокировка неактивна.");
  public static final ErrorCode E914 = new ErrorCode(914, "ФАС не рассчитан.");
  public static final ErrorCode E915 = new ErrorCode(915, "Блокировки в йенах должны быть целым числом");
  public static final ErrorCode E916 = new ErrorCode(916, "Блокировки связана с другим экземпляром продукта");
  public static final ErrorCode E917 = new ErrorCode(917, "Блокировка такого типа уже установлена");
  public static final ErrorCode E918 = new ErrorCode(918, "Продукт не ведется в PPSA");
  public static final ErrorCode E919 = new ErrorCode(919, "Тип блокировки 3 (ЗСК) не обрабатывается в PPSA");
  public static final ErrorCode E925 = new ErrorCode(925, "Класс продукта не соответствует типу техареста");

  // 16xx
  public static final ErrorCode E1600 = new ErrorCode(1600, "Экземпляр продукта не найден.");
  public static final ErrorCode E1601 = new ErrorCode(1601, "Не верный статус экземпляра продукта.");
  public static final ErrorCode E1603 = new ErrorCode(1603, "Экземпляр продукта принадлежит другому клиенту.");
  public static final ErrorCode E1629 = new ErrorCode(1629, "Экземпляр продукта неактивен (находится в статусе close)");

  // 19xx
  public static final ErrorCode E1900 = new ErrorCode(1900, "Операция не выполнена, ошибка в хэш-токене разблокировки.");

  // 20xx
  public static final ErrorCode E2000 = new ErrorCode(
      2000,
      "Операции запрещены. Экземпляр продукта находится в процессе ресегментирования.");
  public static final ErrorCode E2112 = new ErrorCode(2112, "229F, не задан обязательный параметр %s");
}
