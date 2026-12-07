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
