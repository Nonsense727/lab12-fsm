# Лаборатори №12 — Загварт суурилсан тест ба мини model checker

**Оюутан:** Т. Амармэнд  
**Оюутны код:** B232270036  
**Хичээл:** F.CSA313 — Программ хангамжийн чанарын баталгаа ба тест (2026)  
**Репозитор:** https://github.com/Nonsense727/lab12-fsm

---

## 0. Ажлын орчин

```
$ export JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home
$ export PATH="$JAVA_HOME/bin:$PATH"

$ java -version
openjdk version "21.0.12.1" 2026-08-18
OpenJDK Runtime Environment Homebrew (build 21.0.12.1)
OpenJDK 64-Bit Server VM Homebrew (build 21.0.12.1, mixed mode, sharing)

$ mvn -version
Apache Maven 3.10.0 (c43a36b8d67be7e0805a411bc0898af1a51f5472)
Maven home: /opt/homebrew/Cellar/maven/3.10.0/libexec
Java version: 21.0.12.1, vendor: Homebrew, runtime: /opt/homebrew/Cellar/openjdk@21/21.0.12.1/libexec/openjdk.jdk/Contents/Home
Default locale: en_MN, platform encoding: UTF-8, time zone: Asia/Ulaanbaatar
OS name: "mac os x", version: "27.2.1", arch: "aarch64", family: "mac"
```

`pom.xml` нь `maven.compiler.release=17` тул JDK 21 дээр release 17-оор
compile хийгдэж байна. Бүх `mvn` команд дээр дээрх `JAVA_HOME`-ыг
экспортолсон.

---

## A. FSM-ийн Mermaid загвар

```mermaid
stateDiagram-v2
    state "IDLE (зоосгүй)" as IDLE
    state "READY (зоос орсон)" as READY
    state "SOLD_OUT (бохь дууссан)" as SOLD_OUT

    [*] --> IDLE : new GumballMachine(n) [n > 0]
    [*] --> SOLD_OUT : new GumballMachine(n) [n == 0]

    IDLE --> READY : insertCoin / hasCoin=true (true)
    IDLE --> IDLE : ejectCoin / үл тоомсорлоно (false)
    IDLE --> IDLE : turnCrank / үл тоомсорлоно (false)
    IDLE --> IDLE : refill(n) [n > 0] / gumballs += n (true)

    READY --> READY : insertCoin / илүү зоосыг буцаана (false)
    READY --> IDLE : ejectCoin / hasCoin=false (true)
    READY --> IDLE : turnCrank [gumballs > 1] / gumballs--, dispensed++, hasCoin=false (true)
    READY --> SOLD_OUT : turnCrank [gumballs == 1] / gumballs--, dispensed++, hasCoin=false (true)
    READY --> READY : refill(n) [n > 0] / gumballs += n (true)

    SOLD_OUT --> SOLD_OUT : insertCoin / зоосыг шууд буцаана (false)
    SOLD_OUT --> SOLD_OUT : ejectCoin / үл тоомсорлоно (false)
    SOLD_OUT --> SOLD_OUT : turnCrank / үл тоомсорлоно (false)
    SOLD_OUT --> IDLE : refill(n) [n > 0] / gumballs += n, state=IDLE (true)

    note right of READY
        refill(n ≤ 0) нь бүх төлөвт guard=false:
        өөрчлөлт хийхгүй, false буцаана.
    end note
```

Шилжилтийн тоо: **13** (IDLE 4, READY 5, SOLD_OUT 4) + эхлэлийн 2.
`READY + turnCrank` нь `gumballs > 1` бол IDLE, `gumballs == 1` бол SOLD_OUT
гэсэн хоёр guard-тай тул 12 биш 13 шилжилт гарна. `refill(n ≤ 0)` нь
шилжилт үүсгэхгүй, зөвхөн `false` буцаах салбар тул диаграм дээр note-оор
тэмдэглэв.

---

## B. Шилжилтийн 100% хамралттай тестүүд

`src/test/java/mn/edu/must/sqat/GumballMachineTest.java` — 16 тест
(13 шилжилт + эхлэлийн 2 + `refill(n ≤ 0)` guard-ийн 1 тест).

| № | Эх төлөв | Event | Guard | Очих төлөв | Тестийн нэр |
|---|----------|-------|-------|------------|--------------|
| S1 | — (new) | `new GumballMachine(n)` | `n > 0` | IDLE | `testInitialIdle` |
| S2 | — (new) | `new GumballMachine(n)` | `n == 0` | SOLD_OUT | `testInitialSoldOut` |
| 1 | IDLE | `insertCoin` | — | READY | `testIdleInsertCoinGoesReady` |
| 2 | IDLE | `ejectCoin` | — (үл тоомсорлоно) | IDLE | `testIdleEjectCoinIgnored` |
| 3 | IDLE | `turnCrank` | — (үл тоомсорлоно) | IDLE | `testIdleTurnCrankIgnored` |
| 4 | IDLE | `refill(n)` | `n > 0` | IDLE | `testIdleRefillAddsGumballs` |
| 5 | READY | `insertCoin` | — (илүү зоос буцаана) | READY | `testReadyInsertCoinIgnored` |
| 6 | READY | `ejectCoin` | — | IDLE | `testReadyEjectCoinReturnsToIdle` |
| 7 | READY | `turnCrank` | `gumballs > 1` | IDLE | `testReadyTurnCrankWithGumballsLeftGoesIdle` |
| 8 | READY | `turnCrank` | `gumballs == 1` | SOLD_OUT | `testReadyTurnCrankLastGumballSoldOut` |
| 9 | READY | `refill(n)` | `n > 0` | READY | `testReadyRefillStaysReady` |
| 10 | SOLD_OUT | `insertCoin` | — (зоос буцаана) | SOLD_OUT | `testSoldOutInsertCoinIgnored` |
| 11 | SOLD_OUT | `ejectCoin` | — (үл тоомсорлоно) | SOLD_OUT | `testSoldOutEjectCoinIgnored` |
| 12 | SOLD_OUT | `turnCrank` | — (үл тоомсорлоно) | SOLD_OUT | `testSoldOutTurnCrankIgnored` |
| 13 | SOLD_OUT | `refill(n)` | `n > 0` | IDLE | `testSoldOutRefillGoesIdle` |

`refill(n ≤ 0)` нь шилжилт үүсгэхгүй `false` салбар тул 13-ын тоонд
ороогүй; түүнийг `testRefillNonPositiveIgnored` шалгана.

`mvn clean test 2>&1 | tee results/mvn-test-B.txt`-ийн үр дүн:

```
Tests run: 16, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

**Юу батлав:** Шилжилт бүрийн очих төлөв, буцаах утга, үлдэгдэл
`gumballs`, `dispensed`, `hasCoin`-ийн сонгосон богино дараалал дахь
утгыг батална; 13 шилжилт бүр дор хаяж нэг тестээр хамрагдсан.

**Юу батлаж чадсангүй:** Тест бүр зөвхөн нэг бэлтгэлийн дараах нэг
шилжилтийг шалгадаг тул дурын урт дараалалд I1–I3 инвариант хадгалагдахыг
батлахгүй. Ялангуяа `testReadyTurnCrankLastGumballSoldOut` нь сүүлийн бохь
зарагдсаны дараах `hasCoin`-ийг шалгаагүй — иймээс I3 зөрчигдөж байгааг
энэ шатанд тестүүд «ногоон» байх замаар алдсан.

---

## C. Мини bounded model checker ба сөрөг жишээ

`src/test/java/mn/edu/must/sqat/ExplorerTest.java` нь JUnit тест. 4 event
(`insertCoin`, `ejectCoin`, `turnCrank`, `refill(2)`), гүн 0–5, эхлэлийн
бохь 0, 1, 3. Итератив гүнзгийрүүлэлтээр хайж, зөрчил олдсон ч бүх
дарааллыг үргэлжлүүлэн шалгана.

`mvn test -Dtest=ExplorerTest 2>&1 | tee results/checker-bug.txt`:

```
=== Mini bounded model checker (iterative deepening) ===
Events: insertCoin, ejectCoin, turnCrank, refill(2)
Initial gumballs: [0, 1, 3], max depth: 5
depth 0: 3 executions, 0 violating sequences
depth 1: 12 executions, 0 violating sequences
depth 2: 48 executions, 1 violating sequences
depth 3: 192 executions, 7 violating sequences
depth 4: 768 executions, 35 violating sequences
depth 5: 3072 executions, 153 violating sequences
------------------------------------------------------
TOTAL checked executions: 4095
Non-empty sequences: 4092
TOTAL violating sequences: 196
SHORTEST COUNTEREXAMPLE: initial gumballs=1, depth=2
  sequence: insertCoin -> turnCrank
  violated: I3 (hasCoin <=> READY): hasCoin=true, state=SOLD_OUT
------------------------------------------------------
```

Иймээс checker нь **4095 гүйцэтгэл** (хоосон дарааллыг тооцохгүй бол
4092) шалгаж, **196 дараалал** дээр инвариант зөрчсөн. Хамгийн богино
сөрөг жишээ нь **эхлэлийн бохь 1**, дараалал **`insertCoin → turnCrank`**,
зөрчигдсөн инвариант **I3** (`hasCoin=true` байхад `state=SOLD_OUT`).

**Хэсэг B яагаад алдсан бэ:** Хэсэг B-д `insertCoin` (тест 1) болон
сүүлийн бохь гаргах `turnCrank` (тест 8) хоёулаа тусдаа ногоон байсан.
Тест 8 нь `state=SOLD_OUT`, `gumballs=0`, `dispensed=1`-ийг шалгасан ч
`hasCoin`-ийг шалгаагүй. Тиймээс хоёр шилжилт тус тусдаа зөв мэт харагдаж,
зөвхөн тэдгээрийн дарааллын эцсийн төлөвт үүсэх I3 зөрчил тестийн
assert-д өлгөөнд ороогүй. Checker нь дарааллын дараа I3-ыг шалгадаг тул
үүнийг барьсан.

---

## D. Алдааг засах ба дахин баталгаажуулах

### D1 — Регресс тест (засварын өмнө улаан)

`GumballMachineTest`-д checker-ийн хамгийн богино сөрөг жишээг энгийн
JUnit тест болгон нэмэв:

```java
@Test
void testRegressionLastGumballClearsCoin() {
    GumballMachine m = new GumballMachine(1);
    assertTrue(m.insertCoin());
    assertTrue(m.turnCrank());

    assertEquals(State.SOLD_OUT, m.getState());
    assertEquals(0, m.getGumballs());
    assertEquals(1, m.getDispensed());
    assertFalse(m.hasCoin(), "I3: hasCoin зөвхөн READY үед true байх ёстой");
}
```

`mvn test -Dtest=GumballMachineTest 2>&1 | tee results/mvn-test-regression-red.txt`:

```
Tests run: 17, Failures: 1, Errors: 0, Skipped: 0
testRegressionLastGumballClearsCoin: expected false, but was true
BUILD FAILURE
```

Регресс тест улаан болсон нь алдаа бодитоор байгааг, мөн тест нь түүнийг
барих чадвартайг баталж байна.

### D2 — Засвар

`turnCrank()` дотор сүүлийн бохь зарагдсан `else` салбарт `hasCoin = false`
тохируулаагүй байсан. Засварын diff:

```diff
         gumballs--;
         dispensed++;
         if (gumballs > 0) {
-            hasCoin = false;
             state = State.IDLE;
         } else {
             state = State.SOLD_OUT;
         }
+        hasCoin = false;   // I3: READY-ээс гарсны дараа зоос үлдэхгүй
         return true;
```

Засварын дараа checker дахин ажиллуулав
(`mvn test -Dtest=ExplorerTest 2>&1 | tee results/checker-clean.txt`):

```
depth 0: 3 executions, 0 violating sequences
depth 1: 12 executions, 0 violating sequences
depth 2: 48 executions, 0 violating sequences
depth 3: 192 executions, 0 violating sequences
depth 4: 768 executions, 0 violating sequences
depth 5: 3072 executions, 0 violating sequences
------------------------------------------------------
TOTAL checked executions: 4095
Non-empty sequences: 4092
TOTAL violating sequences: 0
SHORTEST COUNTEREXAMPLE: none
------------------------------------------------------
BUILD SUCCESS
```

Бүх тест (регресс орно) `mvn clean test 2>&1 | tee results/mvn-test-final.txt`:

```
Tests run: 18, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

**«Гүн 5 хүртэл зөрчилгүй» гэдэг нь «алдаагүй» гэсэн бүрэн БАТАЛГАА мөн
үү?** Үгүй. Энэ нь зөвхөн сонгосон 4 event, эхлэлийн 0/1/3 бохь, гүн ≤ 5
гэсэн хязгаарлагдсан хүрээнд I1–I3 хадгалагдсаныг батална; үүнээс урт
дараалал, өөр эхлэлийн утга эсвэл өөр event нэмэгдвэл шинэ зөрчил гарч
болно. Мөн I1–I3 нь зөвхөн заасан инвариантууд бөгөөд машины бүх
функциональ шаардлагыг (жишээ нь `dispensed`-ийн нийт зөв байдал)
бүрэн дүрслэхгүй. Тиймээс энэ нь bounded proof — тодорхой хүрээнд
баталгаа, бүх боломжит гүйцэтгэлд баталгаа биш.

---

## Дүгнэлт

Загвараас тест гаргах нь 13 шилжилтийг системтэйгээр хамруулж, шилжилт
бүрийн эх төлөв, guard, очих төлөв, буцаах утгыг тодорхой болгосон.
Гэхдээ шилжилтийн 100% хамралт нь дарааллын эцсийн төлөвийн инвариантыг
батлахгүй: Хэсэг B-ийн бүх тест ногоон байсан ч `insertCoin → turnCrank`
дарааллын дараа I3 зөрчигдөж байсныг алдсан. Инвариант шалгалт нь 4095
богино гүйцэтгэл дээр I1–I3-ыг шалгаж, 196 зөрчилтэй дараалал, тэдгээрийн
хамгийн богино сөрөг жишээг олж, яг аль инвариант хэзээ зөрчигдсөнийг
харуулсан. Иймээс загварт суурилсан тест нь регресс хамгаалалт болж,
bounded checker нь дизайны алдааг илрүүлэх хэрэгсэл болж, хоёулаа
бие биеийг нөхсөн. TLA+ мэт багаж нь энэ лабын C хэсгийг «том» болгоно:
төлөвийн орон зай, specification хэл, temporal property, fairness,
model checking/abstraction зэрэг нэмэгдэж, илүү баялаг загварыг илүү
хүчирхэг шалгах боломжтой. Гэхдээ жижиг FSM-ийн хувьд гараар бичсэн
30 орчим мөрт checker нь ойлгомжтой, хурдан, шаардлагад хангалттай байсан.
Гол сургамж нь: тест нь сонгосон жишээн дээр, баталгаажуулалт нь
тодорхой хүрээний бүх боломжит зан төлөв дээр ажилладаг тул хүрээгээ
зөв тодорхойлох нь чухал.

---

## Нэмэлт: AI өнцөг

Спецификацийг AI туслахад өгч Mermaid stateDiagram гаргуулахад 12
шилжилт гаргаж, `READY + turnCrank`-ийн `gumballs > 1` ба `gumballs == 1`
гэсэн хоёр guard-ыг нэг шилжилт болгон нэгтгэж алдсан. AI нь
`refill(n ≤ 0)`-ийн guard=false салбарыг тэмдэглээгүй, мөн IDLE/SOLD_OUT
дээрх үл тоомсорлогдох self-loop-уудыг орхигдуулсан. Guard-уудыг заримд
нь event-ийн оронд activity дээр тавьсан тул шилжилтийн утга буруу
уншигдах эрсдэлтэй байсан. Инвариант асуухад AI I1–I3-тай ижил гурвыг
санал болгосон бөгөөд нэмэлтээр `dispensed + gumballs == анхны бохь`
гэсэн санаа гаргасан; гэхдээ `refill` байвал энэ тэгшитгэл зөв болохгүй
тул «нийт refill-ийг нэмсэн» хувилбар болгон засах шаардлагатай. Тиймээс
AI-ийн диаграмыг шууд ашиглахгүй, дээрх 13 шилжилт, guard, үл
тоомсорлолтыг гараар нөхөж, GitHub дээр рендерлэгдэхийг шалгасан.

---

## Репозиторийн бүтэц ба нотолгоо

```
lab12-fsm/
├── pom.xml
├── .gitignore
├── README.md
├── results/
│   ├── mvn-test-B.txt
│   ├── checker-bug.txt
│   ├── mvn-test-regression-red.txt
│   ├── checker-clean.txt
│   └── mvn-test-final.txt
└── src/
    ├── main/java/mn/edu/must/sqat/GumballMachine.java
    └── test/java/mn/edu/must/sqat/
        ├── GumballMachineTest.java   (17 тест)
        └── ExplorerTest.java         (1 checker тест)
```

Бүх `results/` файл нь тухайн алхмын бодит `mvn` гаралт бөгөөд README-д
бичсэн тоонуудтай таарна. `target/`, IDE-ийн хавтас, хичээлийн `.docx`
репод ороогүй. Энэ тайланг бэлтгэхдээ AI туслах ашигласан; бүх кодыг
ажиллуулж, гаралтыг `results/` файлуудтай тулгаж шалгасан.
