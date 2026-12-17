# Kuvakehys

**Motion-activated photo frame for old Android tablets, powered by your self-hosted [Immich](https://immich.app) library.**
Built for a Samsung Galaxy Tab S 10.5 (SM-T805, Android 6.0.1), no Google services, no cloud, no Gradle.
*Documentation below is in Finnish. License: MIT.*

---

Kuvakehys tekee vanhasta tabletista digitaalisen kuvakehyksen. Kuvat tulevat Immichin jakolinkistä. Etukamera
tunnistaa liikkeen: kun joku tulee huoneeseen, näyttö herää, ja kun liikettä ei ole ollut hetkeen, näyttö sammuu.

## Ominaisuudet

**Kuvat**
- Kuvat Immichin jakolinkistä (`/share/...` tai `/s/...`), ei API-avainta
- Toimii vanhan `assets`-listan, albumirajapinnan ja uudemman timeline-rajapinnan kanssa
- Paikallinen välimuisti: kuvat näkyvät, vaikka palvelin ei vastaisi
- Uudet kuvat tulevat automaattisesti mukaan, poistetut poistuvat

**Esitys**
- Ristihäivytys ja **Ken Burns** -liike
- **Pystykuvat rinnakkain** vaakanäytöllä
- **Tänä päivänä X vuotta sitten**: saman päivän kuvat aiemmilta vuosilta painottuvat ja saavat merkin
- **Uusien kuvien painotus**: juuri jakoon lisätyt kuvat näkyvät useammin
- Kuvan tiedot: päivämäärä, paikka ja henkilöt (Immichin metatiedoista)
- Kello, päivämäärä, **sää** (Open-Meteo) ja **kalenteri** (iCal) lasipaneelissa

**Liike ja näyttö**
- Liiketunnistus etukameralla myös näytön ollessa pimeänä (kirkkausnormalisoitu ruuduerotus, ei reagoi pelkkään valon muutokseen)
- Valmiustila säädettävän ajan jälkeen, jokainen liike nollaa ajastimen
- **Automaattinen kirkkaus** valoisuusanturilla
- **Yöaikataulu**: yöllä liike ei herätä näyttöä

**Ohjaus**
- **Kioskitila** (device owner): ei lukitusnäyttöä eikä tilariviä, sovellus on kotinäkymä ja käynnistyy itsestään
- iPadOS 26 -henkinen **asetusvalikko** (pidä sormea kuvan päällä hetken)
- **Home Assistant**: webhook-tapahtumat ja HTTP-ohjausrajapinta
- **Selainetäohjaus** kotiverkossa

## Laitteisto ja vaatimukset

| | |
|---|---|
| Tabletti | Testattu: Samsung SM-T805 (Android 6.0.1, API 23). Toimii todennäköisesti muillakin Android 6+ -laitteilla, joissa on kamera. |
| Virta | Tabletti kannattaa pitää jatkuvasti laturissa, koska kamera on koko ajan päällä. |
| Immich | Jakolinkki albumiin, ilman salasanaa. Android 6 ei luota uusiin Let's Encrypt -juuriin; sovellus tuo omat juurivarmenteensa, mutta paikallinen `http://` on varmin. |
| Tietokone | Windows ja [SDK Platform-Tools](https://developer.android.com/tools/releases/platform-tools) (adb) asennusta varten |

## Pika-aloitus

1. **Tablettiin USB-virheenkorjaus:** Asetukset → Tietoja laitteesta → napauta *Koontiversio* 7 kertaa → Kehittäjäasetukset → *USB-virheenkorjaus*.
2. **Kansio:** kopioi `scripts/windows` esim. kansioon `C:\SM-T805` ja pura Platform-Tools alikansioon `platform-tools`.
3. **Tehdasasetusten palautus** (suositus): device owner -tila vaatii, ettei laitteella ole tilejä. Käyttöönotossa yhdistä Wi-Fi, mutta ohita Google- ja Samsung-tilit ja näytön lukitus.
4. Aja järjestyksessä:

| Skripti | Tehtävä |
|---|---|
| `01_diagnostiikka.bat` | Laitteen tiedot, tilit ja sovelluslista lokiin |
| `02_puhdistus.bat` | Poistaa bloatwaren (`poistettavat.txt`), säätää animaatiot ja käynnistää uudelleen |
| `03_asennus.bat` | Asentaa sovelluksen, antaa oikeudet ja asettaa device owneriksi |
| `04_paivitys.bat` | Päivittää sovelluksen uuteen versioon |
| `05_naytto.bat` | Kuvakaappaus ja loki |
| `06_testi.bat` | Päivitys + kuvakaappaukset asetusvalikosta |

Lokit tallentuvat kansioon `logs`.

> **Huom:** `02_puhdistus.bat` poistaa sovellukset käyttäjältä (`pm uninstall --user 0`). Järjestelmäosioon ei kosketa:
> tehdasasetusten palautus tuo kaiken takaisin. Lista on Samsung SM-T805:lle; tarkista se ennen käyttöä muilla laitteilla.

## Asetukset

Asetusvalikko aukeaa, kun pitää sormea kuvan päällä hetken. Lyhyt napautus vaihtaa seuraavaan kuvaan.

| Osio | Asetukset |
|---|---|
| Esitys | Kuvan näyttöaika, satunnainen järjestys, Ken Burns, pystykuvat rinnakkain |
| Kuvat & Immich | Jakolinkki, päivitysväli, tänä päivänä -painotus, uusien kuvien painotus |
| Tiedot näytöllä | Kello, kuvan tiedot, sää ja sijainti, iCal-kalenteri |
| Liiketunnistus | Herkkyys (reaaliaikainen liikemittari), kamera, valmiustilan viive |
| Näyttö & yö | Automaattinen kirkkaus, yöaikataulu |
| Kotiautomaatio | Home Assistant -webhook, selainetäohjaus ja portti |
| Järjestelmä | Laitehallinnan tila, IP-osoite, Wi-Fi, Android-asetukset |

### Omat oletusasetukset käännösvaiheessa

Henkilökohtaiset oletukset (esim. Immich-jakolinkki) voi leipoa APK:hon tiedostolla `app/assets/local.properties`,
joka **ei ole gitissä**:

```properties
shareUrl=http://192.168.1.10:2283/share/JAKOAVAIN
placeName=Helsinki
lat=60.1699
lon=24.9384
calendarUrl=
haWebhook=
```

Malli: `app/assets/local.properties.example`.

## Home Assistant

Kuvakehys lähettää tapahtumat webhookiin ja ottaa vastaan ohjauskomentoja HTTP:llä (oletusportti `8080`).

**Tapahtumat** (POST JSON webhookiin): `motion` (enintään 30 s välein), `screen_on`, `screen_off`

```json
{"event": "motion", "device": "Kuvakehys", "images": 128}
```

**Ohjausrajapinta:**

| Polku | Toiminto |
|---|---|
| `/api/status` | Tila JSON-muodossa (näyttö, viimeisin liike, liikearvo, kuvamäärä) |
| `/api/wake` | Herättää näytön |
| `/api/sleep` | Valmiustilaan |
| `/api/next` | Seuraava kuva |
| `/api/sync` | Päivittää kuvat Immichista |

Esimerkki: tabletti liiketunnistimena ja näytön herätys ovikellosta.

```yaml
# configuration.yaml
rest_command:
  kuvakehys_wake:
    url: http://TABLETIN-IP:8080/api/wake
    method: post

automation:
  - alias: Kuvakehys - liike olohuoneessa
    trigger:
      - platform: webhook
        webhook_id: kuvakehys
        allowed_methods: [POST]
        local_only: true
    condition: "{{ trigger.json.event == 'motion' }}"
    action:
      - service: input_datetime.set_datetime
        target: { entity_id: input_datetime.olohuone_viimeisin_liike }
        data: { timestamp: "{{ now().timestamp() }}" }

  - alias: Kuvakehys - herätä ovikellosta
    trigger:
      - platform: state
        entity_id: binary_sensor.ovikello
        to: "on"
    action:
      - service: rest_command.kuvakehys_wake
```

Webhook-osoite tabletin asetuksiin: `http://HOMEASSISTANT:8123/api/webhook/kuvakehys`

## Selainetäohjaus

Kun *Selainetäohjaus* on päällä, osoitteessa `http://TABLETIN-IP:8080/` on asetussivu, jolla voi muuttaa kaikkia
asetuksia ja herättää tai nukuttaa näytön. Sivulla ei ole salasanaa: käytä sitä vain luotetussa kotiverkossa.

## Rakentaminen

Projekti ei käytä Gradlea eikä AndroidX:ää: koko sovellus on Android-frameworkin päällä, joten käännös vaatii vain:

- JDK 17 tai uudempi
- Android build-tools **30.0.3** (Linux): `build-tools_r30.0.3-linux.zip`
- Android platform **23**: `platform-23_r03.zip` (`android.jar`)

```bash
cd app
./build.sh /polku/build-tools/android-11 /polku/platforms/android-6.0/android.jar
# -> app/build/Kuvakehys.apk
```

`build.sh` kääntää resurssit (aapt2), Javan (`--release 8`), poistaa `MethodParameters`-attribuutit (vanha d8 ei
tunne JDK 21:n muotoa, ks. `strip_mp.py`), tekee dex-tiedoston (d8) ja allekirjoittaa APK:n (apksigner).

> **Säilytä allekirjoitusavain** `app/kuvakehys.keystore`. Se luodaan ensimmäisellä käännöksellä, eikä se ole gitissä.
> Päivitys on allekirjoitettava samalla avaimella. Muuten sovellus on poistettava, ja device owner -tilan saa takaisin
> vain tehdasasetusten palautuksella.

## Muutosten julkaisu

`julkaise.bat` (Windows) hakee ensin uusimmat muutokset GitHubista ja näyttää muuttuneet tiedostot. Sen jälkeen se kysyy
kuvauksen, tekee commitin ja pushaa. Skripti keskeytyy, jos muutoksissa on allekirjoitusavain tai `local.properties`.

## Rakenne

```
app/src/fi/zukovits/kuvakehys/
  SlideshowActivity   esitys, Ken Burns, pystykuvaparit, lasipaneelit, valoanturi
  MotionService       etupalvelu: kamera, liiketunnistus, herätys/valmiustila, yöaikataulu, HA-webhook
  ImmichSync          jakolinkin kuvat ja metatiedot välimuistiin
  Playlist            painotettu esitysjärjestys (tänä päivänä, uudet kuvat)
  Meta                kuvan metatiedot (<id>.json)
  Info                sää (Open-Meteo) ja kalenteri (iCal)
  WebServer           HTTP-rajapinta ja selainetäohjaus
  SettingsActivity    iOS 26 -tyylinen asetusvalikko
  IosViews            kytkin, liukusäädin ja liikemittari
  Prefs               asetusskeema (sama skeema tabletille ja selaimelle)
  Net                 HTTP ja Mozillan juurivarmenteet Android 6:lle
```

### Liiketunnistus lyhyesti

Kamerakuva (pienin tuettu esikatselukoko) luetaan noin kolme kertaa sekunnissa. Y-kanava pienennetään 32×24-ruudukoksi
ja normalisoidaan keskikirkkauteen, jolloin automaattivalotus tai näytön oma valo eivät laukaise tunnistusta.
Liikkeeksi lasketaan, kun riittävän moni ruutu muuttuu kahdessa peräkkäisessä mittauksessa. Kuvanvaihdon ja heräämisen
jälkeiset 2,5 sekuntia ohitetaan.

## Vianetsintä

| Oire | Syy ja korjaus |
|---|---|
| *Ei kuvia vielä* | Katso näytön Immich-rivi. `Network is unreachable` = Wi-Fi puuttuu. `0 kuvaa` = jako on tyhjä tai jakolinkki on väärä. |
| Näyttö ei sammu | Laitehallinta ei ole aktiivinen: tarkista *Järjestelmä*-osio. Ilman sitä näyttö sammuu vain järjestelmän aikakatkaisulla. |
| Näyttö herää itsestään | Laske herkkyyttä ja katso *Liike nyt* -mittaria tyhjässä huoneessa. |
| Device owner epäonnistuu | Laitteella on tilejä. Poista ne tai palauta tehdasasetukset ennen `03_asennus.bat`:ia. |
| Sää ei näy | HTTPS-yhteys estetty tai sijainti väärä. Katso loki: `05_naytto.bat` → `logs/05_loki.txt`. |

## Kiitokset ja inspiraatio

- [Immich](https://immich.app): itse ylläpidetty kuvakirjasto
- [ImmichFrame](https://github.com/immichFrame/ImmichFrame) ja [Immich Kiosk](https://github.com/damongolding/immich-kiosk): ideoita pystykuvapareihin, Ken Burnsiin, yötilaan ja säähän
- [Open-Meteo](https://open-meteo.com): avoin sääpalvelu
- Juurivarmenteet: Mozillan CA-lista ([certifi](https://github.com/certifi/python-certifi), MPL 2.0)

Projekti ei liity Immichiin.

## Lisenssi

[MIT](LICENSE) © 2026 Janek Zukovits.
Poikkeus: `app/assets/cacert.pem` (Mozillan juurivarmennelista) on lisensoitu [MPL 2.0](https://mozilla.org/MPL/2.0/) -lisenssillä.
