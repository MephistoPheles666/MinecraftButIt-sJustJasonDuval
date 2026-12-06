# Jason Voices – Minecraft Java 26.3 / Fabric

**Szerző / creator:** Sir Mephisto Pheles  
**Licenc:** [MIT-0 (MIT No Attribution)](../LICENSE)

**1.0.3:** Minden új sebzés megszakítja az előző sebzéshangot, és azonnal elindítja a következő sort, várakozás nélkül. Licenc és szerzői metaadatok egységesítve.

**1.0.2:** Játék közbeni, elmentett be-/kikapcsoló: F8, Mod Menu vagy kliensparancs.

**1.0.1:** megszűnt a Fabric API `>=0.169.0` verziókorlátja. A mod a Minecraft 26.3-hoz kompatibilis Fabric API-t fogadja el, és nem csomagol saját Fabric API JAR-t. A 0.168.0+26.3 megtartható.

49 162 helyi voiceline-ból készült, eseményfüggő mob-, NPC- és játékosbeszéd. A hangok a mod JAR-jában vannak, külön resource packot nem kell bekapcsolni.

## Telepítés

1. **Minecraft Java 26.3**, **Java 25**, **Fabric Loader 0.20.1 vagy újabb** szükséges.
2. A régi Jason Voices JAR-t vedd ki, és a kiadási ZIP `mods` mappájából az új **Jason Voices JAR-t** tedd a helyére. A már telepített, Minecraft 26.3-hoz való **Fabric API maradhat**; nincs előírt 0.169.0 minimum.
3. Indítsd a Fabric-profilt, és lépj be egy világba. Egyszemélyes játékban a szerverrész automatikusan elindul.
4. Többjátékos használathoz a szerveren és a hangokat halló játékosoknál is telepítsd a modot és a Fabric API-t.

A ZIP nem resource pack. A fejlesztői `-sources.jar` nem telepítendő mod.

## Be- és kikapcsolás játék közben

- **F8**: megnyitja a Jason Voices beállítómenüt. A **Beszéd: BE/KI** gomb azonnal kapcsol; nem kell kilépni a világból.
- **Mod Menu → Jason Voices → Beállítások**: ugyanaz a menü. A Mod Menu opcionális, nélküle is teljesen használható a kapcsoló.
- **`/jasonvoicesclient`**: megnyitja a menüt. Az `on`, `off` és `toggle` alparancs közvetlenül kapcsol; nem kér operátori jogot.
- Az F8 átállítható a **Beállítások → Irányítás → Billentyűk → Jason Voices** kategóriában.

Kikapcsoláskor a futó saját beszéd azonnal leáll, és visszatérnek az eredeti mobhangok. Bekapcsolva a következő eseménytől folytatódik a beszéd. A választást a `config/jasonvoices-client.json` fájl menti, újraindítás után is megmarad. Multiplayerben ez a saját kliensed kapcsolója; más játékosok hangbeállításait nem módosítja. Ha nincs bekapcsolt hallgató, a szerver nem fogyaszt új sort a listákból. A szerver `enabled: false` beállítását a klienskapcsoló nem írja felül.

## Viselkedés

| Esemény | Készlet |
| --- | --- |
| Mob/NPC idle | Önálló semleges reakciók: yeah, okay, alright/all right, huh, wow, hmm, sure stb. |
| Mob/NPC sérülés | Düh, sértés, tiltakozás, káromkodás, fenyegetés és félelem teljes kategóriái |
| Mob/NPC halál | Elköszönések és szomorú kijelentések |
| Falusival beszélgetés/kereskedés | Semleges, helyeslő válaszok, rövid köszönések és köszönetek |
| Játékos idle/hurt/death | Külön konfigurálható profilok |
| Bányászás | Ásáshoz és kőhöz kapcsolódó sorok |
| Aranyérc feltörése | Külön aranytalálós készlet |
| Rönk feltörése | Favágós sorok és rövid reakciók |
| Tehén/mooshroom megölése | Külön készlet, benne a tényleges „Bye, cow.” felvétellel |
| Más élőlény megölése | Általános ölés utáni megjegyzések |
| Tehénnel interakció | A meglévő „Hey, cow!” felvételek és rövid reakciók |

Az aktivitásmegjegyzések alapból **10% eséllyel** indulnak a sikeres esemény után, **8 másodperces** játékoscooldownnal. A bányászás/favágás eseménye a tényleges blokkfeltörés. Az aranyra utaló sorok csak aranyércnél szólnak.

Minden regisztrált entity-típushoz automatikusan létrejön az idle/hurt/death profil, a további modok típusainál is. A lejátszás élő mobokra, NPC-kre, mannequin NPC-kre és játékosokra érvényes; a díszlet armor standokra nem. A natív ambient/hurt/death hang hiánya nem akadály: a mod eseményeket és tartalék életpontfigyelést használ.

## Ismétlés és időzítés

- Egy készleten belül minden **külön hangfájl** egyszer kerül sorra, mielőtt új kör indul.
- A következő kör sorrendje megváltozik; az első fájl nem egyezhet az előző kör utolsójával.
- A világ `data/jasonvoices-shuffle.json` fájlja megőrzi a ciklust rendes újraindításkor is.
- Az azonos tartalmú alap-készletek közös ciklust használnak. Az új mobok nem kezdenek friss listát.
- Egy szereplő egyszerre egy sort mond. Minden új sebzés megszakítja az idle-t vagy az előző sérüléssort, és a következő fájlt indítja. A halál elsőbbséget kap.
- Alapból legfeljebb 3 közeli szereplő beszél, köztük legfeljebb egy idle. A kihagyott esemény nem fogyaszt hangot a listából.
- Az azonos szöveg különböző felvételei külön fájloknak számítanak.

Alap idle-idő: moboknál 30–90, a játékosnál 45–120 másodperc. Harci célponttal rendelkező mob nem idle-beszél. A játékos mozgása, aktív interakciói és nyitott tároló/kereskedő menüje késlelteti saját idle-jét. A hangok térben szólnak, alapból 32 blokkról hallhatók; a saját játékoshang közvetlen.

## Beállítás

A sebzéshangoknak nincs külön várakozási idejük. A korábbi `hurtCooldownTicks` mezőt a mod már figyelmen kívül hagyja; a meglévő konfigurációt nem kell kézzel átírni. Csak a játék által ténylegesen alkalmazott sebzés vált ki új sérüléshangot.

Az első világindítás után: **`config/jasonvoices.json`**. A ZIP `config-example` mappájában tiszta alapbeállítás található. 20 tick = 1 másodperc.

| Mező | Alapérték |
| --- | --- |
| `activityChance` | `0.10` |
| `activityCooldownTicks` | `160` |
| `tradeCooldownTicks` | `50` |
| `mobIdleMinTicks` / `mobIdleMaxTicks` | `600` / `1800` |
| `playerIdleMinTicks` / `playerIdleMaxTicks` | `900` / `2400` |
| `maxNearbySpeakers` | `3` |
| `mobVolume` / `playerVolume` | `0.85` / `0.9` |
| `hearingRange` | `32`, legfeljebb 32 |

`enabled`: saját beszéd engedélyezése. `muteVanillaVoices`: eredeti entity-beszéd leváltása. A lépések, blokkhangok és más mechanikai hangok megmaradnak.

`entityPools`: entity-azonosítónként külön idle/hurt/death készlet, például `minecraft:iron_golem`, `minecraft:mannequin`, `minecraft:player`.

`customPools`: saját listák a mellékelt `hangjegyzek.csv` klipazonosítóiból. Legalább 3 külön fájl ajánlott. Hibás vagy üres listánál alap-készletből egészít ki a mod. Példa részlet:

```json
{
  "customPools": {"sajat_hurt": ["part1_000001", "part1_000002", "part1_000003"]},
  "entityPools": {
    "minecraft:iron_golem": {"idle": "mob_idle", "hurt": "sajat_hurt", "death": "mob_death"}
  }
}
```

A példabeli azonosítókat cseréld a kívánt soraidra a jegyzékből. Dedikált szerveren az eseményütemezést a szerver konfigurációja irányítja; a kliens saját enabled/muteVanillaVoices kapcsolói helyi kikapcsolásra használhatók.

## Parancsok

- `/jasonvoices status` – hangok és készletek száma.
- `/jasonvoices reload` – konfiguráció újraolvasása.
- `/jasonvoices test mob_hurt` – sérüléslista következő eleme.
- `/jasonvoices test mob_death` – halálhangteszt.
- `/jasonvoices test player_kill_cow` – tehénölés utáni készlet tesztje.
- `/jasonvoices line part2_030924` – közvetlen „Bye, cow.” meghallgatás.

A reload/test/line operátori vagy gamemaster jogosultságot igényel. A line kézi meghallgatás, nem része az automatikus ciklusnak. A tesztparancsoknál várd meg az előző sor végét.

## Ellenőrzés és forrás

A játékteszt F8-cal nyitja meg a valódi képernyőt, gombnyomással ki- és bekapcsol, ellenőrzi a futó hangok leállítását, az eredeti mobhangok visszatérését, a beállítás mentését és a szerveroldali hallgatóállapotot. A Mod Menu 21.0.1 külön opcionális futtatásban szerepel.

Mind a 49 162 felvétel mono, 24 kHz-es, streaming Ogg/Vorbis változatban szerepel. A konvertált fájlok kódolása, csatornaszáma és hossza automatizáltan ellenőrizve. A hangulat- és témacímkék a korábbi szöveges besorolásból származnak; az irónia és a többértelmű mondatok miatt egy-egy sor nem mindig illik tökéletesen a helyzethez.

`TEST-REPORT.json`: tényleges build-, unit-, Minecraft-játékteszt- és csomagellenőrzés. Ugyanazt a korábbi API-val fordított modkódot külön Fabric API-futtatókörnyezetekkel vizsgáljuk. A kliensjáték-teszt külön tesztvilágban ellenőrzi a hálózati kézfogást, hangfeloldást, natív ambient nélküli mobot, mannequin NPC-t, kereskedést, blokk- és ölési eseményeket és a játékos idle/hurt/death kategóriáit.

A jelentés külön tartalmazza a valódi játékfuttatások verzióit és a 26.3-hoz kiadott API-k bináris felületének ellenőrzését. Utóbbi a használt osztályok, hívások és callbackek meglétét vizsgálja; önmagában nem játékfuttatás. A kompatibilitási mátrix újrafuttatható: `tools/test_api_compatibility.py`.

Fejlesztői fordítás: `build.ps1`; játékteszttel: `build.ps1 -GameTest`. Új hangimport: `tools/build_voice_assets.py`, FFmpeg és az eredeti projektmappa szükséges. A kész mod használatához Python és FFmpeg nem kell. A generált hangok és a Minecraft/Gradle cache nem Git-forrás.

A hanganyag a felhasználó meglévő helyi M4A-gyűjteményéből származik. A projekt licence MIT-0; a szerző Sir Mephisto Pheles.

Technikai alap: [Fabric 26.3](https://fabricmc.net/2026/09/15/263.html), [Fabric automatikus tesztelés](https://docs.fabricmc.net/develop/automatic-testing).
