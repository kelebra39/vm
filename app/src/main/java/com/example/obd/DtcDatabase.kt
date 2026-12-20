package com.example.obd

data class DtcDefinition(
  val code: String,
  val titleRu: String,
  val descriptionRu: String,
  val vm25HintRu: String?,
  val severity: DtcSeverity,
)

object DtcDatabase {

  private val definitions: List<DtcDefinition> =
    listOf(
      // --- Воздух, наддув и датчики давления ---
      DtcDefinition(
        code = "P0100",
        titleRu = "Неисправность цепи расходомера воздуха (MAF)",
        descriptionRu = "Отсутствует или недостоверный сигнал от датчика массового расхода воздуха.",
        vm25HintRu = "Проверьте разъём ДМРВ (Bosch) после воздушного фильтра, целостность проводки и герметичность патрубка до турбины.",
        severity = DtcSeverity.WARNING,
      ),
      DtcDefinition(
        code = "P0101",
        titleRu = "Выход сигнала MAF за допустимые пределы",
        descriptionRu = "Показания расходомера не соответствуют расчётным по оборотам и наддуву.",
        vm25HintRu = "Часто появляется при заклинившем клапане EGR, подсосе воздуха после ДМРВ или загрязнении чувствительного элемента.",
        severity = DtcSeverity.WARNING,
      ),
      DtcDefinition(
        code = "P0105",
        titleRu = "Неисправность цепи датчика давления наддува (MAP)",
        descriptionRu = "Сбой питания или сигнальной линии датчика абсолютного давления во впускном коллекторе.",
        vm25HintRu = "На VM 2.5 TD проверьте тонкую резиновую трубку от коллектора к датчику MAP и 3-контактный разъём.",
        severity = DtcSeverity.CRITICAL,
      ),
      DtcDefinition(
        code = "P0106",
        titleRu = "Некорректный диапазон сигнала датчика MAP",
        descriptionRu = "Давление во впуске не меняется при прогазовке или не совпадает с атмосферным при заглушенном двигателе.",
        vm25HintRu = "Осмотрите шланг на MAP на предмет трещин, масла и конденсата; проверьте опорное напряжение 5 В.",
        severity = DtcSeverity.WARNING,
      ),
      DtcDefinition(
        code = "P0107",
        titleRu = "Низкий уровень сигнала датчика MAP",
        descriptionRu = "Обрыв цепи или замыкание сигнального провода MAP на массу.",
        vm25HintRu = "Проверьте проводку от датчика давления наддува к жгуту ЭБУ Bosch MSA 15.",
        severity = DtcSeverity.WARNING,
      ),
      DtcDefinition(
        code = "P0108",
        titleRu = "Высокий уровень сигнала датчика MAP",
        descriptionRu = "Замыкание сигнала MAP на +5В/+12В или сильный передув.",
        vm25HintRu = "Проверьте массу датчика MAP и работу перепускного клапана турбины (wastegate).",
        severity = DtcSeverity.CRITICAL,
      ),
      DtcDefinition(
        code = "P0110",
        titleRu = "Неисправность цепи датчика температуры воздуха (IAT)",
        descriptionRu = "Некорректный сигнал датчика температуры воздуха на впуске.",
        vm25HintRu = "Датчик IAT встроен в корпус ДМРВ или во впускной патрубок после интеркулера — проверьте контакты.",
        severity = DtcSeverity.INFO,
      ),
      DtcDefinition(
        code = "P0112",
        titleRu = "Низкий уровень сигнала датчика IAT (высокая темп.)",
        descriptionRu = "Замыкание цепи датчика температуры впускного воздуха на массу.",
        vm25HintRu = "Осмотрите провода у разъёма интеркулера/ДМРВ.",
        severity = DtcSeverity.INFO,
      ),
      DtcDefinition(
        code = "P0113",
        titleRu = "Высокий уровень сигнала датчика IAT (обрыв)",
        descriptionRu = "Обрыв цепи датчика температуры воздуха на впуске (ЭБУ видит -40 °C).",
        vm25HintRu = "Проверьте фишку ДМРВ/IAT на окисление.",
        severity = DtcSeverity.INFO,
      ),
      DtcDefinition(
        code = "P0115",
        titleRu = "Неисправность цепи датчика температуры ОЖ (ECT)",
        descriptionRu = "Неверный или пропадающий сигнал датчика температуры охлаждающей жидкости.",
        vm25HintRu = "На VM 425 OHV датчик стоит на головке/водяном коллекторе — от него зависят время работы свечей накала и опережение впрыска.",
        severity = DtcSeverity.WARNING,
      ),
      DtcDefinition(
        code = "P0117",
        titleRu = "Низкий уровень сигнала ДТОЖ (замыкание на массу)",
        descriptionRu = "ЭБУ фиксирует аномально высокую температуру ОЖ.",
        vm25HintRu = "Проверьте проводку датчика ОЖ на перетирание о блок двигателя.",
        severity = DtcSeverity.WARNING,
      ),
      DtcDefinition(
        code = "P0118",
        titleRu = "Высокий уровень сигнала ДТОЖ (обрыв цепи)",
        descriptionRu = "Разрыв цепи датчика температуры ОЖ — ЭБУ переходит в аварийный режим по прогреву.",
        vm25HintRu = "При обрыве свечи накала греются максимальное время, а вентиляторы могут включаться постоянно.",
        severity = DtcSeverity.WARNING,
      ),
      DtcDefinition(
        code = "P0120",
        titleRu = "Неисправность датчика положения педали газа (TPS / APP)",
        descriptionRu = "Сбой сигнала потенциометра электронной педали акселератора.",
        vm25HintRu = "На VM 2.5 TD педаль электронная (drive-by-wire). Проверьте разъём под педалью и дорожки потенциометра.",
        severity = DtcSeverity.CRITICAL,
      ),
      DtcDefinition(
        code = "P0121",
        titleRu = "Некорректный диапазон сигнала педали газа",
        descriptionRu = "Расхождение сигналов основного канала педали и концевика холостого хода.",
        vm25HintRu = "Осмотрите узел педали газа и проводку к моторному щиту на наличие влаги.",
        severity = DtcSeverity.WARNING,
      ),
      DtcDefinition(
        code = "P0180",
        titleRu = "Неисправность датчика температуры топлива",
        descriptionRu = "Сбой сигнала датчика температуры солярки в ТНВД.",
        vm25HintRu = "Датчик находится внутри верхней крышки распределительного ТНВД Bosch VE (EDC). Проверьте 7-контактную круглую фишку ТНВД.",
        severity = DtcSeverity.WARNING,
      ),
      // --- Топливная система, ТНВД, форсунка и наддув ---
      DtcDefinition(
        code = "P0200",
        titleRu = "Неисправность цепи управления впрыском",
        descriptionRu = "Сбой в цепи дозатора топлива или управляющей форсунки.",
        vm25HintRu = "Для VM 2.5 TD проверьте жгут ТНВД Bosch VE/EDC и разъём управляющей форсунки 1-го цилиндра.",
        severity = DtcSeverity.CRITICAL,
      ),
      DtcDefinition(
        code = "P0201",
        titleRu = "Неисправность датчика подъёма иглы (форсунка №1)",
        descriptionRu = "Нет сигнала или обрыв обмотки датчика начала впрыска в первой форсунке.",
        vm25HintRu = "Классическая проблема VM 2.5 TD! Измерьте сопротивление форсунки №1 (норма ~80–120 Ом). При обрыве пропадает тяга и горит Check.",
        severity = DtcSeverity.CRITICAL,
      ),
      DtcDefinition(
        code = "P0215",
        titleRu = "Неисправность электромагнитного клапана отсечки топлива",
        descriptionRu = "ЭБУ фиксирует обрыв или замыкание клапана глушения на ТНВД.",
        vm25HintRu = "Проверьте провод питания 12 В на клапан отсечки ТНВД Bosch и реле ASD / главное реле ЭБУ.",
        severity = DtcSeverity.CRITICAL,
      ),
      DtcDefinition(
        code = "P0216",
        titleRu = "Неисправность цепи регулировки угла опережения впрыска",
        descriptionRu = "Отклонение фактического угла впрыска от заданного ЭБУ.",
        vm25HintRu = "Проверьте клапан опережения внизу ТНВД, чистоту топливного фильтра, отсутствие подсоса воздуха в топливе и сигнал форсунки №1.",
        severity = DtcSeverity.CRITICAL,
      ),
      DtcDefinition(
        code = "P0234",
        titleRu = "Превышение давления наддува (передув турбины)",
        descriptionRu = "Давление во впуске выше допустимого порога — ЭБУ ограничивает подачу топлива.",
        vm25HintRu = "Проверьте закисание тяги вестгейта (wastegate), герметичность шланга на актуатор и клапан управления наддувом.",
        severity = DtcSeverity.CRITICAL,
      ),
      DtcDefinition(
        code = "P0235",
        titleRu = "Неисправность датчика/цепи наддува (Turbo Boost A)",
        descriptionRu = "Недостаточный наддув или сбой датчика давления турбины.",
        vm25HintRu = "Осмотрите патрубки интеркулера на трещины/срыв хомутов, проверьте шланг датчика MAP и работу турбины.",
        severity = DtcSeverity.WARNING,
      ),
      DtcDefinition(
        code = "P0236",
        titleRu = "Выход сигнала датчика наддува за допустимый диапазон",
        descriptionRu = "Давление наддува не соответствует нагрузке и расходу воздуха.",
        vm25HintRu = "Ищите утечку воздуха после турбины (порванный патрубок или пробитый интеркулер).",
        severity = DtcSeverity.WARNING,
      ),
      DtcDefinition(
        code = "P0243",
        titleRu = "Неисправность соленоида управления наддувом (Wastegate)",
        descriptionRu = "Электрический сбой клапана сброса давления турбины.",
        vm25HintRu = "Проверьте электромагнитный клапан (если установлен) и вакуумные/напорные трубки к вестгейту.",
        severity = DtcSeverity.WARNING,
      ),
      // --- Коленвал, свечи накала, EGR ---
      DtcDefinition(
        code = "P0320",
        titleRu = "Неисправность цепи частоты вращения двигателя",
        descriptionRu = "Потеря или искажение импульсов датчика оборотов.",
        vm25HintRu = "Проверьте датчик положения коленвала (ДПКВ) у маховика и датчик подъёма иглы 1-й форсунки.",
        severity = DtcSeverity.CRITICAL,
      ),
      DtcDefinition(
        code = "P0335",
        titleRu = "Неисправность датчика положения коленвала (CKP)",
        descriptionRu = "Отсутствует сигнал ДПКВ при прокрутке стартером или на ходу.",
        vm25HintRu = "Частая причина незапуска 2.5 TD: проверьте зазор датчика у венца маховика, налипание стружки и экран кабеля.",
        severity = DtcSeverity.CRITICAL,
      ),
      DtcDefinition(
        code = "P0336",
        titleRu = "Выход сигнала ДПКВ за пределы / пропуски импульсов",
        descriptionRu = "Нестабильный сигнал датчика коленвала.",
        vm25HintRu = "Осмотрите проводку ДПКВ возле стартера и разъём над колоколом КПП.",
        severity = DtcSeverity.CRITICAL,
      ),
      DtcDefinition(
        code = "P0340",
        titleRu = "Неисправность датчика фаз / синхронизации впрыска",
        descriptionRu = "Нет сигнала синхронизации распредвала / форсунки №1.",
        vm25HintRu = "На VM 2.5 TD роль датчика фаз выполняет управляющая форсунка №1 (G80). Проверьте её сопротивление (~100 Ом) и разъём.",
        severity = DtcSeverity.CRITICAL,
      ),
      DtcDefinition(
        code = "P0380",
        titleRu = "Неисправность цепи свечей накаливания (цепь A)",
        descriptionRu = "Обрыв или короткое замыкание в силовой/управляющей цепи предпускового подогрева.",
        vm25HintRu = "Проверьте силовой предохранитель, реле свечей накала на левом крыле и сами свечи (сопротивление исправной ~0.5–1.5 Ом).",
        severity = DtcSeverity.WARNING,
      ),
      DtcDefinition(
        code = "P0381",
        titleRu = "Неисправность индикатора свечей накаливания",
        descriptionRu = "Сбой в цепи контрольной лампы спирали накала на приборной панели.",
        vm25HintRu = "Проверьте связь реле накала с ЭБУ и приборной панелью.",
        severity = DtcSeverity.INFO,
      ),
      DtcDefinition(
        code = "P0400",
        titleRu = "Неисправность системы рециркуляции ОГ (EGR)",
        descriptionRu = "Нарушен поток отработавших газов через клапан EGR.",
        vm25HintRu = "Проверьте подвижность штока EGR, отсутствие нагара, вакуум от вакуумного насоса и электропневмоклапан.",
        severity = DtcSeverity.WARNING,
      ),
      DtcDefinition(
        code = "P0401",
        titleRu = "Недостаточная пропускная способность EGR",
        descriptionRu = "Клапан EGR не открывается или каналы закоксованы сажей (либо EGR заглушен).",
        vm25HintRu = "Если на машине установлен ДМРВ, глушение EGR может вызывать эту ошибку. Проверьте вакуумные трубки.",
        severity = DtcSeverity.INFO,
      ),
      DtcDefinition(
        code = "P0403",
        titleRu = "Неисправность цепи электроклапана EGR",
        descriptionRu = "Обрыв или замыкание обмотки соленоида управления EGR.",
        vm25HintRu = "Измерьте сопротивление соленоида EGR на моторном щите и проверьте +12 В при включенном зажигании.",
        severity = DtcSeverity.WARNING,
      ),
      // --- Скорость, питание, ЭБУ, трансмиссия ---
      DtcDefinition(
        code = "P0500",
        titleRu = "Нет сигнала датчика скорости автомобиля (VSS)",
        descriptionRu = "ЭБУ не получает данные о скорости движения.",
        vm25HintRu = "Проверьте датчик скорости на коробке передач и его разъём.",
        severity = DtcSeverity.WARNING,
      ),
      DtcDefinition(
        code = "P0560",
        titleRu = "Нарушение напряжения бортовой сети",
        descriptionRu = "Нестабильное или выходящее за норму питание ЭБУ.",
        vm25HintRu = "Проверьте клеммы АКБ, массу двигателя на кузов и зарядку генератора (норма 13.6–14.4 В).",
        severity = DtcSeverity.WARNING,
      ),
      DtcDefinition(
        code = "P0562",
        titleRu = "Пониженное напряжение бортовой сети",
        descriptionRu = "Напряжение ниже порога работы ЭБУ (< 10.5 В).",
        vm25HintRu = "Разряжен АКБ, окислена масса или отказ реле-регулятора генератора.",
        severity = DtcSeverity.WARNING,
      ),
      DtcDefinition(
        code = "P0563",
        titleRu = "Повышенное напряжение бортовой сети",
        descriptionRu = "Перезаряд (> 15.5 В) — опасно для ЭБУ Bosch.",
        vm25HintRu = "Срочно проверьте регулятор напряжения генератора (на Chrysler часто управляется через PCM).",
        severity = DtcSeverity.CRITICAL,
      ),
      DtcDefinition(
        code = "P0600",
        titleRu = "Ошибка внутренней шины связи ЭБУ",
        descriptionRu = "Сбой обмена данными между микроконтроллерами блока управления.",
        vm25HintRu = "Проверьте питание главного реле ЭБУ и отсутствие влаги в разъёме блока.",
        severity = DtcSeverity.CRITICAL,
      ),
      DtcDefinition(
        code = "P0685",
        titleRu = "Неисправность цепи главного реле питания ЭБУ",
        descriptionRu = "Запоздалое или отсутствующее питание через реле ASD / Main Relay.",
        vm25HintRu = "Осмотрите блок предохранителей IPM под капотом — контакты главного реле часто окисляются.",
        severity = DtcSeverity.CRITICAL,
      ),
      DtcDefinition(
        code = "P0700",
        titleRu = "Запрос неисправности от блока АКПП (TCM)",
        descriptionRu = "Блок управления трансмиссией зафиксировал ошибку и зажёг Check Engine.",
        vm25HintRu = "Для чтения детальных кодов АКПП Chrysler обычно требуется DRB-III или чтение по шине TCM.",
        severity = DtcSeverity.WARNING,
      ),
      // --- Chrysler / VM Motori P1xxx специфичные коды ---
      DtcDefinition(
        code = "P1130",
        titleRu = "Неисправность датчика / регулятора давления топлива",
        descriptionRu = "Заводской код отклонения топливной коррекции или дозирования.",
        vm25HintRu = "Проверьте подсос воздуха в топливопроводе от фильтра к ТНВД, чистоту сеточки на входе ТНВД.",
        severity = DtcSeverity.WARNING,
      ),
      DtcDefinition(
        code = "P1281",
        titleRu = "Двигатель слишком долго прогревается",
        descriptionRu = "Температура ОЖ не достигла рабочей за расчётное время.",
        vm25HintRu = "Заклинил термостат в открытом положении (частая болезнь VM 2.5 TD) либо врёт ДТОЖ.",
        severity = DtcSeverity.INFO,
      ),
      DtcDefinition(
        code = "P1282",
        titleRu = "Неисправность цепи реле топливного насоса / подогрева",
        descriptionRu = "Обрыв или замыкание в цепи управления реле подкачки.",
        vm25HintRu = "Проверьте реле в подкапотном блоке предохранителей.",
        severity = DtcSeverity.WARNING,
      ),
      DtcDefinition(
        code = "P1388",
        titleRu = "Неисправность цепи реле автоматического отключения (ASD)",
        descriptionRu = "Сбой управления силовым реле питания ТНВД и датчиков.",
        vm25HintRu = "Поменяйте местами реле ASD с соседним аналогичным (например, реле звукового сигнала) для проверки.",
        severity = DtcSeverity.CRITICAL,
      ),
      DtcDefinition(
        code = "P1389",
        titleRu = "Нет напряжения на выходе реле ASD",
        descriptionRu = "На ЭБУ не приходит силовое питание после включения реле ASD.",
        vm25HintRu = "Проверьте предохранитель ASD и контакты колодки реле под капотом.",
        severity = DtcSeverity.CRITICAL,
      ),
      DtcDefinition(
        code = "P1390",
        titleRu = "Смещение фаз газораспределения (синхронизация)",
        descriptionRu = "Расхождение сигналов датчика коленвала и управляющей форсунки №1.",
        vm25HintRu = "На VM 2.5 TD привод ГРМ шестерёнчатый — проверьте правильность установки ТНВД и состояние демпфера/шпонки.",
        severity = DtcSeverity.CRITICAL,
      ),
      DtcDefinition(
        code = "P1391",
        titleRu = "Прерывистый сигнал датчика коленвала или форсунки №1",
        descriptionRu = "Кратковременное пропадание импульсов оборотов/впрыска.",
        vm25HintRu = "Очень частый код на Caravan/Voyager! Осмотрите проводку форсунки №1 (пересыхает от жары над ГБЦ) и разъём ДПКВ.",
        severity = DtcSeverity.CRITICAL,
      ),
      DtcDefinition(
        code = "P1489",
        titleRu = "Неисправность цепи реле высокой скорости вентилятора ОЖ",
        descriptionRu = "Обрыв или КЗ в обмотке управления реле вентилятора радиатора.",
        vm25HintRu = "Проверьте блок реле вентиляторов под передним левым лонжероном / у фары (слабое место Caravan 96–00).",
        severity = DtcSeverity.WARNING,
      ),
      DtcDefinition(
        code = "P1490",
        titleRu = "Неисправность цепи реле низкой скорости вентилятора ОЖ",
        descriptionRu = "Сбой цепи первой ступени охлаждения радиатора.",
        vm25HintRu = "Проверьте твердотельное реле вентилятора на левом лонжероне за бампером — частая причина перегрева 2.5 TD.",
        severity = DtcSeverity.WARNING,
      ),
      DtcDefinition(
        code = "P1491",
        titleRu = "Неисправность цепи реле вентиляторов радиатора",
        descriptionRu = "Общая электрическая ошибка управления электровентиляторами.",
        vm25HintRu = "Осмотрите силовые разъёмы вентиляторов и жгут под левой фарой на коррозию.",
        severity = DtcSeverity.WARNING,
      ),
      DtcDefinition(
        code = "P1492",
        titleRu = "Высокий уровень сигнала датчика температуры АКБ / среды",
        descriptionRu = "Обрыв датчика температуры под аккумулятором (для коррекции зарядки).",
        vm25HintRu = "Датчик стоит на площадке под АКБ — разъём часто разъедает электролит или вода.",
        severity = DtcSeverity.INFO,
      ),
      DtcDefinition(
        code = "P1684",
        titleRu = "Аккумулятор отключался в течение последних 50 запусков",
        descriptionRu = "Информационный код Chrysler о снятии клеммы АКБ или глубоком разряде.",
        vm25HintRu = "Не является поломкой — код исчезает сам после 50 циклов запуска двигателя без снятия клеммы.",
        severity = DtcSeverity.INFO,
      ),
      DtcDefinition(
        code = "P1685",
        titleRu = "Получен неверный ключ иммобилайзера (SKIM / VTSS)",
        descriptionRu = "Блок иммобилайзера заблокировал запуск или подачу топлива.",
        vm25HintRu = "Попробуйте запасной ключ, проверьте антенну-кольцо на замке зажигания и батарейку брелока (если штатная сигнализация).",
        severity = DtcSeverity.CRITICAL,
      ),
      DtcDefinition(
        code = "P1694",
        titleRu = "Нет сообщений от блока двигателя по шине CCD",
        descriptionRu = "Потеря связи по внутренней шине Chrysler CCD.",
        vm25HintRu = "Проверьте скрутку шины CCD (бело-фиолетовый / бело-чёрный провода) в ногах водителя и разъём приборки.",
        severity = DtcSeverity.WARNING,
      ),
      DtcDefinition(
        code = "P1698",
        titleRu = "Нет ответа от блока АКПП / смежного модуля по шине CCD",
        descriptionRu = "ЭБУ не видит пакеты данных по шине CCD.",
        vm25HintRu = "На дизелях с МКПП иногда появляется как артефакт кодировки или при окислении разъёма приборной панели.",
        severity = DtcSeverity.INFO,
      ),
      // --- 2-значные коды самодиагностики Chrysler / DRB-III (ключом ON-OFF-ON-OFF-ON) ---
      DtcDefinition(
        code = "DRB-12",
        titleRu = "Код 12 (Ключ / DRB-III): Отключался аккумулятор",
        descriptionRu = "Питание ЭБУ (клемма АКБ) отключалось в течение последних 50 запусков (аналог P1684).",
        vm25HintRu = "Информационный код Chrysler, неисправностью не является.",
        severity = DtcSeverity.INFO,
      ),
      DtcDefinition(
        code = "DRB-13",
        titleRu = "Код 13 (Ключ / DRB-III): Нет изменений сигнала датчика MAP",
        descriptionRu = "Разница показаний давления во впуске при запуске недостаточна (аналог P0106 / P0105).",
        vm25HintRu = "Проверьте трубку от коллектора к датчику MAP и его 3-пиновый разъём.",
        severity = DtcSeverity.WARNING,
      ),
      DtcDefinition(
        code = "DRB-14",
        titleRu = "Код 14 (Ключ / DRB-III): Низкий/высокий сигнал датчика MAP",
        descriptionRu = "Напряжение датчика давления наддува вышло за рабочие пределы (< 0.2 В или > 4.8 В, аналог P0107/P0108).",
        vm25HintRu = "Осмотрите проводку датчика наддува и питание +5 В на среднем/крайнем контакте.",
        severity = DtcSeverity.CRITICAL,
      ),
      DtcDefinition(
        code = "DRB-15",
        titleRu = "Код 15 (Ключ / DRB-III): Нет сигнала датчика скорости (VSS)",
        descriptionRu = "ЭБУ не видит импульсы скорости движения (аналог P0500).",
        vm25HintRu = "Проверьте датчик скорости на КПП и его разъём.",
        severity = DtcSeverity.WARNING,
      ),
      DtcDefinition(
        code = "DRB-17",
        titleRu = "Код 17 (Ключ / DRB-III): Двигатель слишком холодный",
        descriptionRu = "Температура ОЖ долго не выходит на рабочий режим (аналог P1281).",
        vm25HintRu = "Часто заклинивший в открытом положении термостат VM 2.5 TD.",
        severity = DtcSeverity.INFO,
      ),
      DtcDefinition(
        code = "DRB-22",
        titleRu = "Код 22 (Ключ / DRB-III): Ошибка датчика температуры ОЖ (ECT)",
        descriptionRu = "Сигнал ДТОЖ вне допустимого диапазона (аналог P0115 / P0117 / P0118).",
        vm25HintRu = "Измерьте сопротивление ДТОЖ и проверьте разъём на головке блока. Влияет на свечи накала!",
        severity = DtcSeverity.WARNING,
      ),
      DtcDefinition(
        code = "DRB-23",
        titleRu = "Код 23 (Ключ / DRB-III): Ошибка датчика температуры воздуха (IAT)",
        descriptionRu = "Обрыв или КЗ датчика температуры во впуске (аналог P0110 / P0113).",
        vm25HintRu = "Проверьте разъём ДМРВ/датчика температуры после интеркулера.",
        severity = DtcSeverity.INFO,
      ),
      DtcDefinition(
        code = "DRB-24",
        titleRu = "Код 24 (Ключ / DRB-III): Ошибка датчика педали газа (TPS / APP)",
        descriptionRu = "Неверный уровень сигнала потенциометра педали газа (аналог P0120 / P0121).",
        vm25HintRu = "Проверьте разъём электронной педали газа и проводку под панелью.",
        severity = DtcSeverity.CRITICAL,
      ),
      DtcDefinition(
        code = "DRB-27",
        titleRu = "Код 27 (Ключ / DRB-III): Цепь впрыска / управляющей форсунки №1",
        descriptionRu = "Сбой управления дозатором ТНВД или датчиком иглы 1-й форсунки (аналог P0200 / P0201).",
        vm25HintRu = "Прозвоните форсунку №1 (~100 Ом) и проверьте круглую фишку ТНВД Bosch.",
        severity = DtcSeverity.CRITICAL,
      ),
      DtcDefinition(
        code = "DRB-32",
        titleRu = "Код 32 (Ключ / DRB-III): Система рециркуляции EGR",
        descriptionRu = "Отклонение в работе клапана или соленоида EGR (аналог P0400 / P0401).",
        vm25HintRu = "Проверьте вакуумные трубки, соленоид EGR и ход клапана.",
        severity = DtcSeverity.WARNING,
      ),
      DtcDefinition(
        code = "DRB-35",
        titleRu = "Код 35 (Ключ / DRB-III): Цепь реле вентиляторов радиатора",
        descriptionRu = "Неисправность управления вентиляторами ОЖ (аналог P1489 / P1490 / P1491).",
        vm25HintRu = "Осмотрите реле вентиляторов под левой фарой/лонжероном (больное место Caravan).",
        severity = DtcSeverity.WARNING,
      ),
      DtcDefinition(
        code = "DRB-41",
        titleRu = "Код 41 (Ключ / DRB-III): Цепь возбуждения генератора",
        descriptionRu = "Сбой в цепи управления напряжением зарядки.",
        vm25HintRu = "Проверьте щётки генератора и провода от ЭБУ к обмотке возбуждения.",
        severity = DtcSeverity.WARNING,
      ),
      DtcDefinition(
        code = "DRB-42",
        titleRu = "Код 42 (Ключ / DRB-III): Цепь главного реле ASD",
        descriptionRu = "Нет сигнала или сбой реле автоматического отключения (аналог P1388 / P1389).",
        vm25HintRu = "Проверьте реле ASD в подкапотном блоке предохранителей.",
        severity = DtcSeverity.CRITICAL,
      ),
      DtcDefinition(
        code = "DRB-47",
        titleRu = "Код 47 (Ключ / DRB-III): Низкое напряжение зарядки АКБ",
        descriptionRu = "Напряжение сети ниже нормы при работающем двигателе (аналог P0562).",
        vm25HintRu = "Проверьте ремень, генератор, клеммы и массу кузова.",
        severity = DtcSeverity.WARNING,
      ),
      DtcDefinition(
        code = "DRB-54",
        titleRu = "Код 54 (Ключ / DRB-III): Нет синхронизации коленвала / форсунки №1",
        descriptionRu = "Потеря сигнала фаз/впрыска (аналог P0340 / P1391).",
        vm25HintRu = "Для VM 2.5 TD: проверьте ДПКВ и проводку управляющей форсунки 1-го цилиндра.",
        severity = DtcSeverity.CRITICAL,
      ),
      DtcDefinition(
        code = "DRB-55",
        titleRu = "Код 55 (Ключ / DRB-III): Конец вывода кодов самодиагностики",
        descriptionRu = "Сигнал завершения списка ошибок при проверке ключом зажигания.",
        vm25HintRu = "Если до 55 ничего не мигало (кроме 12) — активных кодов нет.",
        severity = DtcSeverity.INFO,
      ),
      DtcDefinition(
        code = "DRB-66",
        titleRu = "Код 66 (Ключ / DRB-III): Нет связи по шине CCD (TCM / BCM)",
        descriptionRu = "Отсутствуют сообщения по внутренней шине Chrysler CCD (аналог P1694 / P1698).",
        vm25HintRu = "ELM327 шину CCD (контакты 3 и 11) не читает — для блоков ABS/Airbag/BCM нужен DRB-III.",
        severity = DtcSeverity.WARNING,
      ),
    )

  private val byCode: Map<String, DtcDefinition> = definitions.associateBy { it.code }

  fun allDefinitions(): List<DtcDefinition> = definitions

  fun lookup(code: String, status: DtcStatus): DtcEntry {
    val normalized = code.trim().uppercase()
    val found = byCode[normalized]
    if (found != null) {
      return DtcEntry(
        code = found.code,
        status = status,
        titleRu = found.titleRu,
        descriptionRu = found.descriptionRu,
        vm25HintRu = found.vm25HintRu,
        severity = found.severity,
      )
    }

    val (fallbackTitle, fallbackDesc, severity) = describeUnknownCode(normalized)
    return DtcEntry(
      code = normalized,
      status = status,
      titleRu = fallbackTitle,
      descriptionRu = fallbackDesc,
      vm25HintRu = "Код отсутствует в локальной базе VM 2.5 TD. Проверьте расшифровку для Bosch EDC MSA 15 / Chrysler CCD.",
      severity = severity,
    )
  }

  fun search(query: String): List<DtcEntry> {
    val q = query.trim().lowercase()
    val filtered =
      if (q.isEmpty()) {
        definitions
      } else {
        definitions.filter { def ->
          def.code.lowercase().contains(q) ||
            def.titleRu.lowercase().contains(q) ||
            def.descriptionRu.lowercase().contains(q) ||
            (def.vm25HintRu?.lowercase()?.contains(q) == true)
        }
      }
    return filtered.map { def ->
      DtcEntry(
        code = def.code,
        status = DtcStatus.REFERENCE,
        titleRu = def.titleRu,
        descriptionRu = def.descriptionRu,
        vm25HintRu = def.vm25HintRu,
        severity = def.severity,
      )
    }
  }

  private fun describeUnknownCode(code: String): Triple<String, String, DtcSeverity> {
    if (code.length < 2) {
      return Triple("Неизвестный код ($code)", "Нестандартный формат ответа ЭБУ.", DtcSeverity.WARNING)
    }
    val prefix = code.take(2)
    return when (prefix) {
      "P0" ->
        Triple(
          "Стандартный код двигателя/трансмиссии ($code)",
          "Общий код SAE OBD-II по силовой установке.",
          DtcSeverity.WARNING,
        )
      "P1" ->
        Triple(
          "Заводской код Chrysler / VM Motori ($code)",
          "Специфический код производителя для систем впрыска, охлаждения или шины CCD.",
          DtcSeverity.WARNING,
        )
      "P2",
      "P3" ->
        Triple(
          "Дополнительный код силовой установки ($code)",
          "Расширенный код системы управления двигателем.",
          DtcSeverity.WARNING,
        )
      "C0",
      "C1" ->
        Triple(
          "Код шасси / АБС ($code)",
          "Неисправность в системе тормозов, датчиках скорости колёс или подвеске.",
          DtcSeverity.WARNING,
        )
      "B0",
      "B1" ->
        Triple(
          "Кузовной код / BCM ($code)",
          "Ошибка электрооборудования салона, климата, подушек или иммобилайзера.",
          DtcSeverity.INFO,
        )
      "U0",
      "U1" ->
        Triple(
          "Ошибка шины передачи данных ($code)",
          "Сбой связи между электронными блоками автомобиля.",
          DtcSeverity.WARNING,
        )
      else ->
        Triple(
          "Диагностический код $code",
          "Код неисправности, возвращённый электронным блоком управления.",
          DtcSeverity.WARNING,
        )
    }
  }
}
