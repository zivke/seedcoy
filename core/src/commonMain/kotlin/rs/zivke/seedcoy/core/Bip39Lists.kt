// SPDX-License-Identifier: MIT
// SPDX-FileCopyrightText: BIP-0039 authors: Marek Palatinus, Pavol Rusnak, Aaron Voisine, Sean Bowe
//
// BIP39's Czech, French, Italian, Portuguese and Spanish word lists, word for word bitcoin/bips
// bip-0039/<language>.txt, in NFKD as published (an accent is a combining mark, written \u03xx here so the
// file is plain ASCII and no editor can recompose it). Bip39Test checks each list's SHA-256. BIP-0039 is under
// the MIT License; its text is in LICENSES/MIT.txt.

package rs.zivke.seedcoy.core

/** Czech: SHA-256 of the published file 7e80e161... */
internal const val BIP39_CZECH: String =
    "abdikace abeceda adresa agrese akce aktovka alej alkohol amputace ananas andulka anekdota anketa antika " +
    "anulovat archa arogance asfalt asistent aspirace astma astronom atlas atletika atol autobus azyl babka " +
    "bachor bacil baculka badatel bageta bagr bahno bakterie balada baletka balkon balonek balvan balza bambus " +
    "bankomat barbar baret barman baroko barva baterka batoh bavlna bazalka bazilika bazuka bedna beran beseda " +
    "bestie beton bezinka bezmoc beztak bicykl bidlo biftek bikiny bilance biograf biolog bitva bizon blahobyt " +
    "blatouch blecha bledule blesk blikat blizna blokovat bloudit blud bobek bobr bodlina bodnout bohatost bojkot " +
    "bojovat bokorys bolest borec borovice bota boubel bouchat bouda boule bourat boxer bradavka brambora branka " +
    "bratr brepta briketa brko brloh bronz broskev brunetka brusinka brzda brzy bublina bubnovat buchta buditel " +
    "budka budova bufet bujarost bukvice buldok bulva bunda bunkr burza butik buvol buzola bydlet bylina bytovka " +
    "bzukot capart carevna cedr cedule cejch cejn cela celer celkem celnice cenina cennost cenovka centrum cenzor " +
    "cestopis cetka chalupa chapadlo charita chata chechtat chemie chichot chirurg chlad chleba chlubit chmel " +
    "chmura chobot chochol chodba cholera chomout chopit choroba chov chrapot chrlit chrt chrup chtivost chudina " +
    "chutnat chvat chvilka chvost chyba chystat chytit cibule cigareta cihelna cihla cinkot cirkus cisterna " +
    "citace citrus cizinec cizost clona cokoliv couvat ctitel ctnost cudnost cuketa cukr cupot cvaknout cval cvik " +
    "cvrkot cyklista daleko dareba datel datum dcera debata dechovka decibel deficit deflace dekl dekret demokrat " +
    "deprese derby deska detektiv dikobraz diktovat dioda diplom disk displej divadlo divoch dlaha dlouho " +
    "dluhopis dnes dobro dobytek docent dochutit dodnes dohled dohoda dohra dojem dojnice doklad dokola doktor " +
    "dokument dolar doleva dolina doma dominant domluvit domov donutit dopad dopis doplnit doposud doprovod " +
    "dopustit dorazit dorost dort dosah doslov dostatek dosud dosyta dotaz dotek dotknout doufat doutnat dovozce " +
    "dozadu doznat dozorce drahota drak dramatik dravec draze drdol drobnost drogerie drozd drsnost drtit drzost " +
    "duben duchovno dudek duha duhovka dusit dusno dutost dvojice dvorec dynamit ekolog ekonomie elektron elipsa " +
    "email emise emoce empatie epizoda epocha epopej epos esej esence eskorta eskymo etiketa euforie evoluce " +
    "exekuce exkurze expedice exploze export extrakt facka fajfka fakulta fanatik fantazie farmacie favorit " +
    "fazole federace fejeton fenka fialka figurant filozof filtr finance finta fixace fjord flanel flirt flotila " +
    "fond fosfor fotbal fotka foton frakce freska fronta fukar funkce fyzika galeje garant genetika geolog " +
    "gilotina glazura glejt golem golfista gotika graf gramofon granule grep gril grog groteska guma hadice hadr " +
    "hala halenka hanba hanopis harfa harpuna havran hebkost hejkal hejno hejtman hektar helma hematom herec " +
    "herna heslo hezky historik hladovka hlasivky hlava hledat hlen hlodavec hloh hloupost hltat hlubina hluchota " +
    "hmat hmota hmyz hnis hnojivo hnout hoblina hoboj hoch hodiny hodlat hodnota hodovat hojnost hokej holinka " +
    "holka holub homole honitba honorace horal horda horizont horko horlivec hormon hornina horoskop horstvo " +
    "hospoda hostina hotovost houba houf houpat houska hovor hradba hranice hravost hrazda hrbolek hrdina hrdlo " +
    "hrdost hrnek hrobka hromada hrot hrouda hrozen hrstka hrubost hryzat hubenost hubnout hudba hukot humr " +
    "husita hustota hvozd hybnost hydrant hygiena hymna hysterik idylka ihned ikona iluze imunita infekce inflace " +
    "inkaso inovace inspekce internet invalida investor inzerce ironie jablko jachta jahoda jakmile jakost " +
    "jalovec jantar jarmark jaro jasan jasno jatka javor jazyk jedinec jedle jednatel jehlan jekot jelen jelito " +
    "jemnost jenom jepice jeseter jevit jezdec jezero jinak jindy jinoch jiskra jistota jitrnice jizva jmenovat " +
    "jogurt jurta kabaret kabel kabinet kachna kadet kadidlo kahan kajak kajuta kakao kaktus kalamita kalhoty " +
    "kalibr kalnost kamera kamkoliv kamna kanibal kanoe kantor kapalina kapela kapitola kapka kaple kapota kapr " +
    "kapusta kapybara karamel karotka karton kasa katalog katedra kauce kauza kavalec kazajka kazeta kazivost " +
    "kdekoliv kdesi kedluben kemp keramika kino klacek kladivo klam klapot klasika klaun klec klenba klepat " +
    "klesnout klid klima klisna klobouk klokan klopa kloub klubovna klusat kluzkost kmen kmitat kmotr kniha knot " +
    "koalice koberec kobka kobliha kobyla kocour kohout kojenec kokos koktejl kolaps koleda kolize kolo komando " +
    "kometa komik komnata komora kompas komunita konat koncept kondice konec konfese kongres konina konkurs " +
    "kontakt konzerva kopanec kopie kopnout koprovka korbel korektor kormidlo koroptev korpus koruna koryto " +
    "korzet kosatec kostka kotel kotleta kotoul koukat koupelna kousek kouzlo kovboj koza kozoroh krabice krach " +
    "krajina kralovat krasopis kravata kredit krejcar kresba kreveta kriket kritik krize krkavec krmelec krmivo " +
    "krocan krok kronika kropit kroupa krovka krtek kruhadlo krupice krutost krvinka krychle krypta krystal kryt " +
    "kudlanka kufr kujnost kukla kulajda kulich kulka kulomet kultura kuna kupodivu kurt kurzor kutil kvalita " +
    "kvasinka kvestor kynolog kyselina kytara kytice kytka kytovec kyvadlo labrador lachtan ladnost laik lakomec " +
    "lamela lampa lanovka lasice laso lastura latinka lavina lebka leckdy leden lednice ledovka ledvina legenda " +
    "legie legrace lehce lehkost lehnout lektvar lenochod lentilka lepenka lepidlo letadlo letec letmo letokruh " +
    "levhart levitace levobok libra lichotka lidojed lidskost lihovina lijavec lilek limetka linie linka linoleum " +
    "listopad litina litovat lobista lodivod logika logoped lokalita loket lomcovat lopata lopuch lord losos lotr " +
    "loudal louh louka louskat lovec lstivost lucerna lucifer lump lusk lustrace lvice lyra lyrika lysina madam " +
    "madlo magistr mahagon majetek majitel majorita makak makovice makrela malba malina malovat malvice maminka " +
    "mandle manko marnost masakr maskot masopust matice matrika maturita mazanec mazivo mazlit mazurka mdloba " +
    "mechanik meditace medovina melasa meloun mentolka metla metoda metr mezera migrace mihnout mihule mikina " +
    "mikrofon milenec milimetr milost mimika mincovna minibar minomet minulost miska mistr mixovat mladost mlha " +
    "mlhovina mlok mlsat mluvit mnich mnohem mobil mocnost modelka modlitba mohyla mokro molekula momentka " +
    "monarcha monokl monstrum montovat monzun mosaz moskyt most motivace motorka motyka moucha moudrost mozaika " +
    "mozek mozol mramor mravenec mrkev mrtvola mrzet mrzutost mstitel mudrc muflon mulat mumie munice muset " +
    "mutace muzeum muzikant myslivec mzda nabourat nachytat nadace nadbytek nadhoz nadobro nadpis nahlas nahnat " +
    "nahodile nahradit naivita najednou najisto najmout naklonit nakonec nakrmit nalevo namazat namluvit nanometr " +
    "naoko naopak naostro napadat napevno naplnit napnout naposled naprosto narodit naruby narychlo nasadit " +
    "nasekat naslepo nastat natolik navenek navrch navzdory nazvat nebe nechat necky nedaleko nedbat neduh negace " +
    "nehet nehoda nejen nejprve neklid nelibost nemilost nemoc neochota neonka nepokoj nerost nerv nesmysl " +
    "nesoulad netvor neuron nevina nezvykle nicota nijak nikam nikdy nikl nikterak nitro nocleh nohavice nominace " +
    "nora norek nositel nosnost nouze noviny novota nozdra nuda nudle nuget nutit nutnost nutrie nymfa obal " +
    "obarvit obava obdiv obec obehnat obejmout obezita obhajoba obilnice objasnit objekt obklopit oblast oblek " +
    "obliba obloha obluda obnos obohatit obojek obout obrazec obrna obruba obrys obsah obsluha obstarat obuv " +
    "obvaz obvinit obvod obvykle obyvatel obzor ocas ocel ocenit ochladit ochota ochrana ocitnout odboj odbyt " +
    "odchod odcizit odebrat odeslat odevzdat odezva odhadce odhodit odjet odjinud odkaz odkoupit odliv odluka " +
    "odmlka odolnost odpad odpis odplout odpor odpustit odpykat odrazka odsoudit odstup odsun odtok odtud odvaha " +
    "odveta odvolat odvracet odznak ofina ofsajd ohlas ohnisko ohrada ohrozit ohryzek okap okenice oklika okno " +
    "okouzlit okovy okrasa okres okrsek okruh okupant okurka okusit olejnina olizovat omak omeleta omezit " +
    "omladina omlouvat omluva omyl onehdy opakovat opasek operace opice opilost opisovat opora opozice opravdu " +
    "oproti orbital orchestr orgie orlice orloj ortel osada oschnout osika osivo oslava oslepit oslnit oslovit " +
    "osnova osoba osolit ospalec osten ostraha ostuda ostych osvojit oteplit otisk otop otrhat otrlost otrok " +
    "otruby otvor ovanout ovar oves ovlivnit ovoce oxid ozdoba pachatel pacient padouch pahorek pakt palanda " +
    "palec palivo paluba pamflet pamlsek panenka panika panna panovat panstvo pantofle paprika parketa parodie " +
    "parta paruka paryba paseka pasivita pastelka patent patrona pavouk pazneht pazourek pecka pedagog pejsek " +
    "peklo peloton penalta pendrek penze periskop pero pestrost petarda petice petrolej pevnina pexeso pianista " +
    "piha pijavice pikle piknik pilina pilnost pilulka pinzeta pipeta pisatel pistole pitevna pivnice pivovar " +
    "placenta plakat plamen planeta plastika platit plavidlo plaz plech plemeno plenta ples pletivo plevel plivat " +
    "plnit plno plocha plodina plomba plout pluk plyn pobavit pobyt pochod pocit poctivec podat podcenit podepsat " +
    "podhled podivit podklad podmanit podnik podoba podpora podraz podstata podvod podzim poezie pohanka pohnutka " +
    "pohovor pohroma pohyb pointa pojistka pojmout pokazit pokles pokoj pokrok pokuta pokyn poledne polibek " +
    "polknout poloha polynom pomalu pominout pomlka pomoc pomsta pomyslet ponechat ponorka ponurost popadat popel " +
    "popisek poplach poprosit popsat popud poradce porce porod porucha poryv posadit posed posila poskok poslanec " +
    "posoudit pospolu postava posudek posyp potah potkan potlesk potomek potrava potupa potvora poukaz pouto " +
    "pouzdro povaha povidla povlak povoz povrch povstat povyk povzdech pozdrav pozemek poznatek pozor pozvat " +
    "pracovat prahory praktika prales praotec praporek prase pravda princip prkno probudit procento prodej " +
    "profese prohra projekt prolomit promile pronikat propad prorok prosba proton proutek provaz prskavka prsten " +
    "prudkost prut prvek prvohory psanec psovod pstruh ptactvo puberta puch pudl pukavec puklina pukrle pult " +
    "pumpa punc pupen pusa pusinka pustina putovat putyka pyramida pysk pytel racek rachot radiace radnice radon " +
    "raft ragby raketa rakovina rameno rampouch rande rarach rarita rasovna rastr ratolest razance razidlo " +
    "reagovat reakce recept redaktor referent reflex rejnok reklama rekord rekrut rektor reputace revize revma " +
    "revolver rezerva riskovat riziko robotika rodokmen rohovka rokle rokoko romaneto ropovod ropucha rorejs " +
    "rosol rostlina rotmistr rotoped rotunda roubenka roucho roup roura rovina rovnice rozbor rozchod rozdat " +
    "rozeznat rozhodce rozinka rozjezd rozkaz rozloha rozmar rozpad rozruch rozsah roztok rozum rozvod rubrika " +
    "ruchadlo rukavice rukopis ryba rybolov rychlost rydlo rypadlo rytina ryzost sadista sahat sako samec " +
    "samizdat samota sanitka sardinka sasanka satelit sazba sazenice sbor schovat sebranka secese sedadlo " +
    "sediment sedlo sehnat sejmout sekera sekta sekunda sekvoje semeno seno servis sesadit seshora seskok seslat " +
    "sestra sesuv sesypat setba setina setkat setnout setrvat sever seznam shoda shrnout sifon silnice sirka " +
    "sirotek sirup situace skafandr skalisko skanzen skaut skeptik skica skladba sklenice sklo skluz skoba skokan " +
    "skoro skripta skrz skupina skvost skvrna slabika sladidlo slanina slast slavnost sledovat slepec sleva " +
    "slezina slib slina sliznice slon sloupek slovo sluch sluha slunce slupka slza smaragd smetana smilstvo " +
    "smlouva smog smrad smrk smrtka smutek smysl snad snaha snob sobota socha sodovka sokol sopka sotva souboj " +
    "soucit soudce souhlas soulad soumrak souprava soused soutok souviset spalovna spasitel spis splav spodek " +
    "spojenec spolu sponzor spornost spousta sprcha spustit sranda sraz srdce srna srnec srovnat srpen srst srub " +
    "stanice starosta statika stavba stehno stezka stodola stolek stopa storno stoupat strach stres strhnout " +
    "strom struna studna stupnice stvol styk subjekt subtropy suchar sudost sukno sundat sunout surikata surovina " +
    "svah svalstvo svetr svatba svazek svisle svitek svoboda svodidlo svorka svrab sykavka sykot synek synovec " +
    "sypat sypkost syrovost sysel sytost tabletka tabule tahoun tajemno tajfun tajga tajit tajnost taktika tamhle " +
    "tampon tancovat tanec tanker tapeta tavenina tazatel technika tehdy tekutina telefon temnota tendence " +
    "tenista tenor teplota tepna teprve terapie termoska textil ticho tiskopis titulek tkadlec tkanina tlapka " +
    "tleskat tlukot tlupa tmel toaleta topinka topol torzo touha toulec tradice traktor tramp trasa traverza " +
    "trefit trest trezor trhavina trhlina trochu trojice troska trouba trpce trpitel trpkost trubec truchlit " +
    "truhlice trus trvat tudy tuhnout tuhost tundra turista turnaj tuzemsko tvaroh tvorba tvrdost tvrz tygr tykev " +
    "ubohost uboze ubrat ubrousek ubrus ubytovna ucho uctivost udivit uhradit ujednat ujistit ujmout ukazatel " +
    "uklidnit uklonit ukotvit ukrojit ulice ulita ulovit umyvadlo unavit uniforma uniknout upadnout uplatnit " +
    "uplynout upoutat upravit uran urazit usednout usilovat usmrtit usnadnit usnout usoudit ustlat ustrnout " +
    "utahovat utkat utlumit utonout utopenec utrousit uvalit uvolnit uvozovka uzdravit uzel uzenina uzlina uznat " +
    "vagon valcha valoun vana vandal vanilka varan varhany varovat vcelku vchod vdova vedro vegetace vejce " +
    "velbloud veletrh velitel velmoc velryba venkov veranda verze veselka veskrze vesnice vespodu vesta veterina " +
    "veverka vibrace vichr videohra vidina vidle vila vinice viset vitalita vize vizitka vjezd vklad vkus vlajka " +
    "vlak vlasec vlevo vlhkost vliv vlnovka vloupat vnucovat vnuk voda vodivost vodoznak vodstvo vojensky vojna " +
    "vojsko volant volba volit volno voskovka vozidlo vozovna vpravo vrabec vracet vrah vrata vrba vrcholek vrhat " +
    "vrstva vrtule vsadit vstoupit vstup vtip vybavit vybrat vychovat vydat vydra vyfotit vyhledat vyhnout " +
    "vyhodit vyhradit vyhubit vyjasnit vyjet vyjmout vyklopit vykonat vylekat vymazat vymezit vymizet vymyslet " +
    "vynechat vynikat vynutit vypadat vyplatit vypravit vypustit vyrazit vyrovnat vyrvat vyslovit vysoko vystavit " +
    "vysunout vysypat vytasit vytesat vytratit vyvinout vyvolat vyvrhel vyzdobit vyznat vzadu vzbudit vzchopit " +
    "vzdor vzduch vzdychat vzestup vzhledem vzkaz vzlykat vznik vzorek vzpoura vztah vztek xylofon zabrat " +
    "zabydlet zachovat zadarmo zadusit zafoukat zahltit zahodit zahrada zahynout zajatec zajet zajistit zaklepat " +
    "zakoupit zalepit zamezit zamotat zamyslet zanechat zanikat zaplatit zapojit zapsat zarazit zastavit zasunout " +
    "zatajit zatemnit zatknout zaujmout zavalit zavelet zavinit zavolat zavrtat zazvonit zbavit zbrusu zbudovat " +
    "zbytek zdaleka zdarma zdatnost zdivo zdobit zdroj zdvih zdymadlo zelenina zeman zemina zeptat zezadu zezdola " +
    "zhatit zhltnout zhluboka zhotovit zhruba zima zimnice zjemnit zklamat zkoumat zkratka zkumavka zlato zlehka " +
    "zloba zlom zlost zlozvyk zmapovat zmar zmatek zmije zmizet zmocnit zmodrat zmrzlina zmutovat znak znalost " +
    "znamenat znovu zobrazit zotavit zoubek zoufale zplodit zpomalit zprava zprostit zprudka zprvu zrada zranit " +
    "zrcadlo zrnitost zrno zrovna zrychlit zrzavost zticha ztratit zubovina zubr zvednout zvenku zvesela zvon " +
    "zvrat zvukovod zvyk"

/** French: SHA-256 of the published file ebc3959a... */
internal const val BIP39_FRENCH: String =
    "abaisser abandon abdiquer abeille abolir aborder aboutir aboyer abrasif abreuver abriter abroger abrupt " +
    "absence absolu absurde abusif abyssal acade\u0301mie acajou acarien accabler accepter acclamer accolade " +
    "accroche accuser acerbe achat acheter aciduler acier acompte acque\u0301rir acronyme acteur actif actuel " +
    "adepte ade\u0301quat adhe\u0301sif adjectif adjuger admettre admirer adopter adorer adoucir adresse adroit " +
    "adulte adverbe ae\u0301rer ae\u0301ronef affaire affecter affiche affreux affubler agacer agencer agile " +
    "agiter agrafer agre\u0301able agrume aider aiguille ailier aimable aisance ajouter ajuster alarmer alchimie " +
    "alerte alge\u0300bre algue alie\u0301ner aliment alle\u0301ger alliage allouer allumer alourdir alpaga " +
    "altesse alve\u0301ole amateur ambigu ambre ame\u0301nager amertume amidon amiral amorcer amour amovible " +
    "amphibie ampleur amusant analyse anaphore anarchie anatomie ancien ane\u0301antir angle angoisse anguleux " +
    "animal annexer annonce annuel anodin anomalie anonyme anormal antenne antidote anxieux apaiser " +
    "ape\u0301ritif aplanir apologie appareil appeler apporter appuyer aquarium aqueduc arbitre arbuste ardeur " +
    "ardoise argent arlequin armature armement armoire armure arpenter arracher arriver arroser arsenic " +
    "arte\u0301riel article aspect asphalte aspirer assaut asservir assiette associer assurer asticot astre " +
    "astuce atelier atome atrium atroce attaque attentif attirer attraper aubaine auberge audace audible augurer " +
    "aurore automne autruche avaler avancer avarice avenir averse aveugle aviateur avide avion aviser avoine " +
    "avouer avril axial axiome badge bafouer bagage baguette baignade balancer balcon baleine balisage bambin " +
    "bancaire bandage banlieue bannie\u0300re banquier barbier baril baron barque barrage bassin bastion bataille " +
    "bateau batterie baudrier bavarder belette be\u0301lier belote be\u0301ne\u0301fice berceau berger berline " +
    "bermuda besace besogne be\u0301tail beurre biberon bicycle bidule bijou bilan bilingue billard binaire " +
    "biologie biopsie biotype biscuit bison bistouri bitume bizarre blafard blague blanchir blessant blinder " +
    "blond bloquer blouson bobard bobine boire boiser bolide bonbon bondir bonheur bonifier bonus bordure borne " +
    "botte boucle boueux bougie boulon bouquin bourse boussole boutique boxeur branche brasier brave brebis " +
    "bre\u0300che breuvage bricoler brigade brillant brioche brique brochure broder bronzer brousse broyeur brume " +
    "brusque brutal bruyant buffle buisson bulletin bureau burin bustier butiner butoir buvable buvette cabanon " +
    "cabine cachette cadeau cadre cafe\u0301ine caillou caisson calculer calepin calibre calmer calomnie calvaire " +
    "camarade came\u0301ra camion campagne canal caneton canon cantine canular capable caporal caprice capsule " +
    "capter capuche carabine carbone caresser caribou carnage carotte carreau carton cascade casier casque " +
    "cassure causer caution cavalier caverne caviar ce\u0301dille ceinture ce\u0301leste cellule cendrier " +
    "censurer central cercle ce\u0301re\u0301bral cerise cerner cerveau cesser chagrin chaise chaleur chambre " +
    "chance chapitre charbon chasseur chaton chausson chavirer chemise chenille che\u0301quier chercher cheval " +
    "chien chiffre chignon chime\u0300re chiot chlorure chocolat choisir chose chouette chrome chute cigare " +
    "cigogne cimenter cine\u0301ma cintrer circuler cirer cirque citerne citoyen citron civil clairon clameur " +
    "claquer classe clavier client cligner climat clivage cloche clonage cloporte cobalt cobra cocasse cocotier " +
    "coder codifier coffre cogner cohe\u0301sion coiffer coincer cole\u0300re colibri colline colmater colonel " +
    "combat come\u0301die commande compact concert conduire confier congeler connoter consonne contact convexe " +
    "copain copie corail corbeau cordage corniche corpus correct corte\u0300ge cosmique costume coton coude " +
    "coupure courage couteau couvrir coyote crabe crainte cravate crayon cre\u0301ature cre\u0301diter " +
    "cre\u0301meux creuser crevette cribler crier cristal crite\u0300re croire croquer crotale crucial cruel " +
    "crypter cubique cueillir cuille\u0300re cuisine cuivre culminer cultiver cumuler cupide curatif curseur " +
    "cyanure cycle cylindre cynique daigner damier danger danseur dauphin de\u0301battre de\u0301biter " +
    "de\u0301border de\u0301brider de\u0301butant de\u0301caler de\u0301cembre de\u0301chirer de\u0301cider " +
    "de\u0301clarer de\u0301corer de\u0301crire de\u0301cupler de\u0301dale de\u0301ductif de\u0301esse " +
    "de\u0301fensif de\u0301filer de\u0301frayer de\u0301gager de\u0301givrer de\u0301glutir de\u0301grafer " +
    "de\u0301jeuner de\u0301lice de\u0301loger demander demeurer de\u0301molir de\u0301nicher de\u0301nouer " +
    "dentelle de\u0301nuder de\u0301part de\u0301penser de\u0301phaser de\u0301placer de\u0301poser " +
    "de\u0301ranger de\u0301rober de\u0301sastre descente de\u0301sert de\u0301signer de\u0301sobe\u0301ir " +
    "dessiner destrier de\u0301tacher de\u0301tester de\u0301tourer de\u0301tresse devancer devenir deviner " +
    "devoir diable dialogue diamant dicter diffe\u0301rer dige\u0301rer digital digne diluer dimanche diminuer " +
    "dioxyde directif diriger discuter disposer dissiper distance divertir diviser docile docteur dogme doigt " +
    "domaine domicile dompter donateur donjon donner dopamine dortoir dorure dosage doseur dossier dotation " +
    "douanier double douceur douter doyen dragon draper dresser dribbler droiture duperie duplexe durable durcir " +
    "dynastie e\u0301blouir e\u0301carter e\u0301charpe e\u0301chelle e\u0301clairer e\u0301clipse e\u0301clore " +
    "e\u0301cluse e\u0301cole e\u0301conomie e\u0301corce e\u0301couter e\u0301craser e\u0301cre\u0301mer " +
    "e\u0301crivain e\u0301crou e\u0301cume e\u0301cureuil e\u0301difier e\u0301duquer effacer effectif effigie " +
    "effort effrayer effusion e\u0301galiser e\u0301garer e\u0301jecter e\u0301laborer e\u0301largir " +
    "e\u0301lectron e\u0301le\u0301gant e\u0301le\u0301phant e\u0301le\u0300ve e\u0301ligible e\u0301litisme " +
    "e\u0301loge e\u0301lucider e\u0301luder emballer embellir embryon e\u0301meraude e\u0301mission emmener " +
    "e\u0301motion e\u0301mouvoir empereur employer emporter emprise e\u0301mulsion encadrer enche\u0300re " +
    "enclave encoche endiguer endosser endroit enduire e\u0301nergie enfance enfermer enfouir engager engin " +
    "englober e\u0301nigme enjamber enjeu enlever ennemi ennuyeux enrichir enrobage enseigne entasser entendre " +
    "entier entourer entraver e\u0301nume\u0301rer envahir enviable envoyer enzyme e\u0301olien e\u0301paissir " +
    "e\u0301pargne e\u0301patant e\u0301paule e\u0301picerie e\u0301pide\u0301mie e\u0301pier e\u0301pilogue " +
    "e\u0301pine e\u0301pisode e\u0301pitaphe e\u0301poque e\u0301preuve e\u0301prouver e\u0301puisant " +
    "e\u0301querre e\u0301quipe e\u0301riger e\u0301rosion erreur e\u0301ruption escalier espadon espe\u0300ce " +
    "espie\u0300gle espoir esprit esquiver essayer essence essieu essorer estime estomac estrade " +
    "e\u0301tage\u0300re e\u0301taler e\u0301tanche e\u0301tatique e\u0301teindre e\u0301tendoir e\u0301ternel " +
    "e\u0301thanol e\u0301thique ethnie e\u0301tirer e\u0301toffer e\u0301toile e\u0301tonnant e\u0301tourdir " +
    "e\u0301trange e\u0301troit e\u0301tude euphorie e\u0301valuer e\u0301vasion e\u0301ventail e\u0301vidence " +
    "e\u0301viter e\u0301volutif e\u0301voquer exact exage\u0301rer exaucer exceller excitant exclusif excuse " +
    "exe\u0301cuter exemple exercer exhaler exhorter exigence exiler exister exotique expe\u0301dier explorer " +
    "exposer exprimer exquis extensif extraire exulter fable fabuleux facette facile facture faiblir falaise " +
    "fameux famille farceur farfelu farine farouche fasciner fatal fatigue faucon fautif faveur favori " +
    "fe\u0301brile fe\u0301conder fe\u0301de\u0301rer fe\u0301lin femme fe\u0301mur fendoir fe\u0301odal fermer " +
    "fe\u0301roce ferveur festival feuille feutre fe\u0301vrier fiasco ficeler fictif fide\u0300le figure " +
    "filature filetage filie\u0300re filleul filmer filou filtrer financer finir fiole firme fissure fixer " +
    "flairer flamme flasque flatteur fle\u0301au fle\u0300che fleur flexion flocon flore fluctuer fluide fluvial " +
    "folie fonderie fongible fontaine forcer forgeron formuler fortune fossile foudre fouge\u0300re fouiller " +
    "foulure fourmi fragile fraise franchir frapper frayeur fre\u0301gate freiner frelon fre\u0301mir " +
    "fre\u0301ne\u0301sie fre\u0300re friable friction frisson frivole froid fromage frontal frotter fruit " +
    "fugitif fuite fureur furieux furtif fusion futur gagner galaxie galerie gambader garantir gardien garnir " +
    "garrigue gazelle gazon ge\u0301ant ge\u0301latine ge\u0301lule gendarme ge\u0301ne\u0301ral ge\u0301nie " +
    "genou gentil ge\u0301ologie ge\u0301ome\u0300tre ge\u0301ranium germe gestuel geyser gibier gicler girafe " +
    "givre glace glaive glisser globe gloire glorieux golfeur gomme gonfler gorge gorille goudron gouffre goulot " +
    "goupille gourmand goutte graduel graffiti graine grand grappin gratuit gravir grenat griffure griller " +
    "grimper grogner gronder grotte groupe gruger grutier gruye\u0300re gue\u0301pard guerrier guide guimauve " +
    "guitare gustatif gymnaste gyrostat habitude hachoir halte hameau hangar hanneton haricot harmonie harpon " +
    "hasard he\u0301lium he\u0301matome herbe he\u0301risson hermine he\u0301ron he\u0301siter heureux hiberner " +
    "hibou hilarant histoire hiver homard hommage homoge\u0300ne honneur honorer honteux horde horizon horloge " +
    "hormone horrible houleux housse hublot huileux humain humble humide humour hurler hydromel hygie\u0300ne " +
    "hymne hypnose idylle ignorer iguane illicite illusion image imbiber imiter immense immobile immuable impact " +
    "impe\u0301rial implorer imposer imprimer imputer incarner incendie incident incliner incolore indexer indice " +
    "inductif ine\u0301dit ineptie inexact infini infliger informer infusion inge\u0301rer inhaler inhiber " +
    "injecter injure innocent inoculer inonder inscrire insecte insigne insolite inspirer instinct insulter " +
    "intact intense intime intrigue intuitif inutile invasion inventer inviter invoquer ironique irradier " +
    "irre\u0301el irriter isoler ivoire ivresse jaguar jaillir jambe janvier jardin jauger jaune javelot jetable " +
    "jeton jeudi jeunesse joindre joncher jongler joueur jouissif journal jovial joyau joyeux jubiler jugement " +
    "junior jupon juriste justice juteux juve\u0301nile kayak kimono kiosque label labial labourer lace\u0301rer " +
    "lactose lagune laine laisser laitier lambeau lamelle lampe lanceur langage lanterne lapin largeur larme " +
    "laurier lavabo lavoir lecture le\u0301gal le\u0301ger le\u0301gume lessive lettre levier lexique " +
    "le\u0301zard liasse libe\u0301rer libre licence licorne lie\u0300ge lie\u0300vre ligature ligoter ligue " +
    "limer limite limonade limpide line\u0301aire lingot lionceau liquide lisie\u0300re lister lithium litige " +
    "littoral livreur logique lointain loisir lombric loterie louer lourd loutre louve loyal lubie lucide " +
    "lucratif lueur lugubre luisant lumie\u0300re lunaire lundi luron lutter luxueux machine magasin magenta " +
    "magique maigre maillon maintien mairie maison majorer malaxer male\u0301fice malheur malice mallette " +
    "mammouth mandater maniable manquant manteau manuel marathon marbre marchand mardi maritime marqueur marron " +
    "marteler mascotte massif mate\u0301riel matie\u0300re matraque maudire maussade mauve maximal me\u0301chant " +
    "me\u0301connu me\u0301daille me\u0301decin me\u0301diter me\u0301duse meilleur me\u0301lange me\u0301lodie " +
    "membre me\u0301moire menacer mener menhir mensonge mentor mercredi me\u0301rite merle messager mesure " +
    "me\u0301tal me\u0301te\u0301ore me\u0301thode me\u0301tier meuble miauler microbe miette mignon migrer " +
    "milieu million mimique mince mine\u0301ral minimal minorer minute miracle miroiter missile mixte mobile " +
    "moderne moelleux mondial moniteur monnaie monotone monstre montagne monument moqueur morceau morsure mortier " +
    "moteur motif mouche moufle moulin mousson mouton mouvant multiple munition muraille mure\u0300ne murmure " +
    "muscle muse\u0301um musicien mutation muter mutuel myriade myrtille myste\u0300re mythique nageur nappe " +
    "narquois narrer natation nation nature naufrage nautique navire ne\u0301buleux nectar ne\u0301faste " +
    "ne\u0301gation ne\u0301gliger ne\u0301gocier neige nerveux nettoyer neurone neutron neveu niche nickel " +
    "nitrate niveau noble nocif nocturne noirceur noisette nomade nombreux nommer normatif notable notifier " +
    "notoire nourrir nouveau novateur novembre novice nuage nuancer nuire nuisible nume\u0301ro nuptial nuque " +
    "nutritif obe\u0301ir objectif obliger obscur observer obstacle obtenir obturer occasion occuper oce\u0301an " +
    "octobre octroyer octupler oculaire odeur odorant offenser officier offrir ogive oiseau oisillon olfactif " +
    "olivier ombrage omettre onctueux onduler one\u0301reux onirique opale opaque ope\u0301rer opinion opportun " +
    "opprimer opter optique orageux orange orbite ordonner oreille organe orgueil orifice ornement orque ortie " +
    "osciller osmose ossature otarie ouragan ourson outil outrager ouvrage ovation oxyde oxyge\u0300ne ozone " +
    "paisible palace palmare\u0300s palourde palper panache panda pangolin paniquer panneau panorama pantalon " +
    "papaye papier papoter papyrus paradoxe parcelle paresse parfumer parler parole parrain parsemer partager " +
    "parure parvenir passion paste\u0300que paternel patience patron pavillon pavoiser payer paysage peigne " +
    "peintre pelage pe\u0301lican pelle pelouse peluche pendule pe\u0301ne\u0301trer pe\u0301nible pensif " +
    "pe\u0301nurie pe\u0301pite pe\u0301plum perdrix perforer pe\u0301riode permuter perplexe persil perte peser " +
    "pe\u0301tale petit pe\u0301trir peuple pharaon phobie phoque photon phrase physique piano pictural " +
    "pie\u0300ce pierre pieuvre pilote pinceau pipette piquer pirogue piscine piston pivoter pixel pizza placard " +
    "plafond plaisir planer plaque plastron plateau pleurer plexus pliage plomb plonger pluie plumage pochette " +
    "poe\u0301sie poe\u0300te pointe poirier poisson poivre polaire policier pollen polygone pommade pompier " +
    "ponctuel ponde\u0301rer poney portique position posse\u0301der posture potager poteau potion pouce poulain " +
    "poumon pourpre poussin pouvoir prairie pratique pre\u0301cieux pre\u0301dire pre\u0301fixe pre\u0301lude " +
    "pre\u0301nom pre\u0301sence pre\u0301texte pre\u0301voir primitif prince prison priver proble\u0300me " +
    "proce\u0301der prodige profond progre\u0300s proie projeter prologue promener propre prospe\u0300re " +
    "prote\u0301ger prouesse proverbe prudence pruneau psychose public puceron puiser pulpe pulsar punaise " +
    "punitif pupitre purifier puzzle pyramide quasar querelle question quie\u0301tude quitter quotient racine " +
    "raconter radieux ragondin raideur raisin ralentir rallonge ramasser rapide rasage ratisser ravager ravin " +
    "rayonner re\u0301actif re\u0301agir re\u0301aliser re\u0301animer recevoir re\u0301citer re\u0301clamer " +
    "re\u0301colter recruter reculer recycler re\u0301diger redouter refaire re\u0301flexe re\u0301former refrain " +
    "refuge re\u0301galien re\u0301gion re\u0301glage re\u0301gulier re\u0301ite\u0301rer rejeter rejouer relatif " +
    "relever relief remarque reme\u0300de remise remonter remplir remuer renard renfort renifler renoncer rentrer " +
    "renvoi replier reporter reprise reptile requin re\u0301serve re\u0301sineux re\u0301soudre respect rester " +
    "re\u0301sultat re\u0301tablir retenir re\u0301ticule retomber retracer re\u0301union re\u0301ussir revanche " +
    "revivre re\u0301volte re\u0301vulsif richesse rideau rieur rigide rigoler rincer riposter risible risque " +
    "rituel rival rivie\u0300re rocheux romance rompre ronce rondin roseau rosier rotatif rotor rotule rouge " +
    "rouille rouleau routine royaume ruban rubis ruche ruelle rugueux ruiner ruisseau ruser rustique rythme " +
    "sabler saboter sabre sacoche safari sagesse saisir salade salive salon saluer samedi sanction sanglier " +
    "sarcasme sardine saturer saugrenu saumon sauter sauvage savant savonner scalpel scandale " +
    "sce\u0301le\u0301rat sce\u0301nario sceptre sche\u0301ma science scinder score scrutin sculpter se\u0301ance " +
    "se\u0301cable se\u0301cher secouer se\u0301cre\u0301ter se\u0301datif se\u0301duire seigneur se\u0301jour " +
    "se\u0301lectif semaine sembler semence se\u0301minal se\u0301nateur sensible sentence se\u0301parer " +
    "se\u0301quence serein sergent se\u0301rieux serrure se\u0301rum service se\u0301same se\u0301vir sevrage " +
    "sextuple side\u0301ral sie\u0300cle sie\u0301ger siffler sigle signal silence silicium simple since\u0300re " +
    "sinistre siphon sirop sismique situer skier social socle sodium soigneux soldat soleil solitude soluble " +
    "sombre sommeil somnoler sonde songeur sonnette sonore sorcier sortir sosie sottise soucieux soudure souffle " +
    "soulever soupape source soutirer souvenir spacieux spatial spe\u0301cial sphe\u0300re spiral stable station " +
    "sternum stimulus stipuler strict studieux stupeur styliste sublime substrat subtil subvenir succe\u0300s " +
    "sucre suffixe sugge\u0301rer suiveur sulfate superbe supplier surface suricate surmener surprise sursaut " +
    "survie suspect syllabe symbole syme\u0301trie synapse syntaxe syste\u0300me tabac tablier tactile tailler " +
    "talent talisman talonner tambour tamiser tangible tapis taquiner tarder tarif tartine tasse tatami tatouage " +
    "taupe taureau taxer te\u0301moin temporel tenaille tendre teneur tenir tension terminer terne terrible " +
    "te\u0301tine texte the\u0300me the\u0301orie the\u0301rapie thorax tibia tie\u0300de timide tirelire tiroir " +
    "tissu titane titre tituber toboggan tole\u0301rant tomate tonique tonneau toponyme torche tordre tornade " +
    "torpille torrent torse tortue totem toucher tournage tousser toxine traction trafic tragique trahir train " +
    "trancher travail tre\u0300fle tremper tre\u0301sor treuil triage tribunal tricoter trilogie triomphe tripler " +
    "triturer trivial trombone tronc tropical troupeau tuile tulipe tumulte tunnel turbine tuteur tutoyer tuyau " +
    "tympan typhon typique tyran ubuesque ultime ultrason unanime unifier union unique unitaire univers uranium " +
    "urbain urticant usage usine usuel usure utile utopie vacarme vaccin vagabond vague vaillant vaincre vaisseau " +
    "valable valise vallon valve vampire vanille vapeur varier vaseux vassal vaste vecteur vedette " +
    "ve\u0301ge\u0301tal ve\u0301hicule veinard ve\u0301loce vendredi ve\u0301ne\u0301rer venger venimeux " +
    "ventouse verdure ve\u0301rin vernir verrou verser vertu veston ve\u0301te\u0301ran ve\u0301tuste vexant " +
    "vexer viaduc viande victoire vidange vide\u0301o vignette vigueur vilain village vinaigre violon " +
    "vipe\u0300re virement virtuose virus visage viseur vision visqueux visuel vital vitesse viticole vitrine " +
    "vivace vivipare vocation voguer voile voisin voiture volaille volcan voltiger volume vorace vortex voter " +
    "vouloir voyage voyelle wagon xe\u0301non yacht ze\u0300bre ze\u0301nith zeste zoologie"

/** Italian: SHA-256 of the published file d392c49f... */
internal const val BIP39_ITALIAN: String =
    "abaco abbaglio abbinato abete abisso abolire abrasivo abrogato accadere accenno accusato acetone achille " +
    "acido acqua acre acrilico acrobata acuto adagio addebito addome adeguato aderire adipe adottare adulare " +
    "affabile affetto affisso affranto aforisma afoso africano agave agente agevole aggancio agire agitare " +
    "agonismo agricolo agrumeto aguzzo alabarda alato albatro alberato albo albume alce alcolico alettone alfa " +
    "algebra aliante alibi alimento allagato allegro allievo allodola allusivo almeno alogeno alpaca alpestre " +
    "altalena alterno alticcio altrove alunno alveolo alzare amalgama amanita amarena ambito ambrato ameba " +
    "america ametista amico ammasso ammenda ammirare ammonito amore ampio ampliare amuleto anacardo anagrafe " +
    "analista anarchia anatra anca ancella ancora andare andrea anello angelo angolare angusto anima annegare " +
    "annidato anno annuncio anonimo anticipo anzi apatico apertura apode apparire appetito appoggio approdo " +
    "appunto aprile arabica arachide aragosta araldica arancio aratura arazzo arbitro archivio ardito arenile " +
    "argento argine arguto aria armonia arnese arredato arringa arrosto arsenico arso artefice arzillo asciutto " +
    "ascolto asepsi asettico asfalto asino asola aspirato aspro assaggio asse assoluto assurdo asta astenuto " +
    "astice astratto atavico ateismo atomico atono attesa attivare attorno attrito attuale ausilio austria " +
    "autista autonomo autunno avanzato avere avvenire avviso avvolgere azione azoto azzimo azzurro babele baccano " +
    "bacino baco badessa badilata bagnato baita balcone baldo balena ballata balzano bambino bandire baraonda " +
    "barbaro barca baritono barlume barocco basilico basso batosta battuto baule bava bavosa becco beffa belgio " +
    "belva benda benevole benigno benzina bere berlina beta bibita bici bidone bifido biga bilancia bimbo " +
    "binocolo biologo bipede bipolare birbante birra biscotto bisesto bisnonno bisonte bisturi bizzarro blando " +
    "blatta bollito bonifico bordo bosco botanico bottino bozzolo braccio bradipo brama branca bravura bretella " +
    "brevetto brezza briglia brillante brindare broccolo brodo bronzina brullo bruno bubbone buca budino buffone " +
    "buio bulbo buono burlone burrasca bussola busta cadetto caduco calamaro calcolo calesse calibro calmo " +
    "caloria cambusa camerata camicia cammino camola campale canapa candela cane canino canotto cantina capace " +
    "capello capitolo capogiro cappero capra capsula carapace carcassa cardo carisma carovana carretto cartolina " +
    "casaccio cascata caserma caso cassone castello casuale catasta catena catrame cauto cavillo cedibile cedrata " +
    "cefalo celebre cellulare cena cenone centesimo ceramica cercare certo cerume cervello cesoia cespo ceto " +
    "chela chiaro chicca chiedere chimera china chirurgo chitarra ciao ciclismo cifrare cigno cilindro ciottolo " +
    "circa cirrosi citrico cittadino ciuffo civetta civile classico clinica cloro cocco codardo codice coerente " +
    "cognome collare colmato colore colposo coltivato colza coma cometa commando comodo computer comune conciso " +
    "condurre conferma congelare coniuge connesso conoscere consumo continuo convegno coperto copione coppia " +
    "copricapo corazza cordata coricato cornice corolla corpo corredo corsia cortese cosmico costante cottura " +
    "covato cratere cravatta creato credere cremoso crescita creta criceto crinale crisi critico croce cronaca " +
    "crostata cruciale crusca cucire cuculo cugino cullato cupola curatore cursore curvo cuscino custode dado " +
    "daino dalmata damerino daniela dannoso danzare datato davanti davvero debutto decennio deciso declino " +
    "decollo decreto dedicato definito deforme degno delegare delfino delirio delta demenza denotato dentro " +
    "deposito derapata derivare deroga descritto deserto desiderio desumere detersivo devoto diametro dicembre " +
    "diedro difeso diffuso digerire digitale diluvio dinamico dinnanzi dipinto diploma dipolo diradare dire " +
    "dirotto dirupo disagio discreto disfare disgelo disposto distanza disumano dito divano divelto dividere " +
    "divorato doblone docente doganale dogma dolce domato domenica dominare dondolo dono dormire dote dottore " +
    "dovuto dozzina drago druido dubbio dubitare ducale duna duomo duplice duraturo ebano eccesso ecco eclissi " +
    "economia edera edicola edile editoria educare egemonia egli egoismo egregio elaborato elargire elegante " +
    "elencato eletto elevare elfico elica elmo elsa eluso emanato emblema emesso emiro emotivo emozione empirico " +
    "emulo endemico enduro energia enfasi enoteca entrare enzima epatite epilogo episodio epocale eppure equatore " +
    "erario erba erboso erede eremita erigere ermetico eroe erosivo errante esagono esame esanime esaudire esca " +
    "esempio esercito esibito esigente esistere esito esofago esortato esoso espanso espresso essenza esso esteso " +
    "estimare estonia estroso esultare etilico etnico etrusco etto euclideo europa evaso evidenza evitato evoluto " +
    "evviva fabbrica faccenda fachiro falco famiglia fanale fanfara fango fantasma fare farfalla farinoso farmaco " +
    "fascia fastoso fasullo faticare fato favoloso febbre fecola fede fegato felpa feltro femmina fendere " +
    "fenomeno fermento ferro fertile fessura festivo fetta feudo fiaba fiducia fifa figurato filo finanza " +
    "finestra finire fiore fiscale fisico fiume flacone flamenco flebo flemma florido fluente fluoro fobico " +
    "focaccia focoso foderato foglio folata folclore folgore fondente fonetico fonia fontana forbito forchetta " +
    "foresta formica fornaio foro fortezza forzare fosfato fosso fracasso frana frassino fratello freccetta " +
    "frenata fresco frigo frollino fronde frugale frutta fucilata fucsia fuggente fulmine fulvo fumante fumetto " +
    "fumoso fune funzione fuoco furbo furgone furore fuso futile gabbiano gaffe galateo gallina galoppo gambero " +
    "gamma garanzia garbo garofano garzone gasdotto gasolio gastrico gatto gaudio gazebo gazzella geco gelatina " +
    "gelso gemello gemmato gene genitore gennaio genotipo gergo ghepardo ghiaccio ghisa giallo gilda ginepro " +
    "giocare gioiello giorno giove girato girone gittata giudizio giurato giusto globulo glutine gnomo gobba golf " +
    "gomito gommone gonfio gonna governo gracile grado grafico grammo grande grattare gravoso grazia greca gregge " +
    "grifone grigio grinza grotta gruppo guadagno guaio guanto guardare gufo guidare ibernato icona identico " +
    "idillio idolo idra idrico idrogeno igiene ignaro ignorato ilare illeso illogico illudere imballo imbevuto " +
    "imbocco imbuto immane immerso immolato impacco impeto impiego importo impronta inalare inarcare inattivo " +
    "incanto incendio inchino incisivo incluso incontro incrocio incubo indagine india indole inedito infatti " +
    "infilare inflitto ingaggio ingegno inglese ingordo ingrosso innesco inodore inoltrare inondato insano " +
    "insetto insieme insonnia insulina intasato intero intonaco intuito inumidire invalido invece invito iperbole " +
    "ipnotico ipotesi ippica iride irlanda ironico irrigato irrorare isolato isotopo isterico istituto istrice " +
    "italia iterare labbro labirinto lacca lacerato lacrima lacuna laddove lago lampo lancetta lanterna lardoso " +
    "larga laringe lastra latenza latino lattuga lavagna lavoro legale leggero lembo lentezza lenza leone lepre " +
    "lesivo lessato lesto letterale leva levigato libero lido lievito lilla limatura limitare limpido lineare " +
    "lingua liquido lira lirica lisca lite litigio livrea locanda lode logica lombare londra longevo loquace " +
    "lorenzo loto lotteria luce lucidato lumaca luminoso lungo lupo luppolo lusinga lusso lutto macabro macchina " +
    "macero macinato madama magico maglia magnete magro maiolica malafede malgrado malinteso malsano malto " +
    "malumore mana mancia mandorla mangiare manifesto mannaro manovra mansarda mantide manubrio mappa maratona " +
    "marcire maretta marmo marsupio maschera massaia mastino materasso matricola mattone maturo mazurca meandro " +
    "meccanico mecenate medesimo meditare mega melassa melis melodia meninge meno mensola mercurio merenda merlo " +
    "meschino mese messere mestolo metallo metodo mettere miagolare mica micelio michele microbo midollo miele " +
    "migliore milano milite mimosa minerale mini minore mirino mirtillo miscela missiva misto misurare mitezza " +
    "mitigare mitra mittente mnemonico modello modifica modulo mogano mogio mole molosso monastero monco mondina " +
    "monetario monile monotono monsone montato monviso mora mordere morsicato mostro motivato motosega motto " +
    "movenza movimento mozzo mucca mucosa muffa mughetto mugnaio mulatto mulinello multiplo mummia munto muovere " +
    "murale musa muscolo musica mutevole muto nababbo nafta nanometro narciso narice narrato nascere nastrare " +
    "naturale nautica naviglio nebulosa necrosi negativo negozio nemmeno neofita neretto nervo nessuno nettuno " +
    "neutrale neve nevrotico nicchia ninfa nitido nobile nocivo nodo nome nomina nordico normale norvegese " +
    "nostrano notare notizia notturno novella nucleo nulla numero nuovo nutrire nuvola nuziale oasi obbedire " +
    "obbligo obelisco oblio obolo obsoleto occasione occhio occidente occorrere occultare ocra oculato odierno " +
    "odorare offerta offrire offuscato oggetto oggi ognuno olandese olfatto oliato oliva ologramma oltre omaggio " +
    "ombelico ombra omega omissione ondoso onere onice onnivoro onorevole onta operato opinione opposto oracolo " +
    "orafo ordine orecchino orefice orfano organico origine orizzonte orma ormeggio ornativo orologio orrendo " +
    "orribile ortensia ortica orzata orzo osare oscurare osmosi ospedale ospite ossa ossidare ostacolo oste otite " +
    "otre ottagono ottimo ottobre ovale ovest ovino oviparo ovocito ovunque ovviare ozio pacchetto pace pacifico " +
    "padella padrone paese paga pagina palazzina palesare pallido palo palude pandoro pannello paolo paonazzo " +
    "paprica parabola parcella parere pargolo pari parlato parola partire parvenza parziale passivo pasticca " +
    "patacca patologia pattume pavone peccato pedalare pedonale peggio peloso penare pendice penisola pennuto " +
    "penombra pensare pentola pepe pepita perbene percorso perdonato perforare pergamena periodo permesso perno " +
    "perplesso persuaso pertugio pervaso pesatore pesista peso pestifero petalo pettine petulante pezzo piacere " +
    "pianta piattino piccino picozza piega pietra piffero pigiama pigolio pigro pila pilifero pillola pilota " +
    "pimpante pineta pinna pinolo pioggia piombo piramide piretico pirite pirolisi pitone pizzico placebo planare " +
    "plasma platano plenario pochezza poderoso podismo poesia poggiare polenta poligono pollice polmonite " +
    "polpetta polso poltrona polvere pomice pomodoro ponte popoloso porfido poroso porpora porre portata posa " +
    "positivo possesso postulato potassio potere pranzo prassi pratica precluso predica prefisso pregiato " +
    "prelievo premere prenotare preparato presenza pretesto prevalso prima principe privato problema procura " +
    "produrre profumo progetto prolunga promessa pronome proposta proroga proteso prova prudente prugna prurito " +
    "psiche pubblico pudica pugilato pugno pulce pulito pulsante puntare pupazzo pupilla puro quadro qualcosa " +
    "quasi querela quota raccolto raddoppio radicale radunato raffica ragazzo ragione ragno ramarro ramingo ramo " +
    "randagio rantolare rapato rapina rappreso rasatura raschiato rasente rassegna rastrello rata ravveduto reale " +
    "recepire recinto recluta recondito recupero reddito redimere regalato registro regola regresso relazione " +
    "remare remoto renna replica reprimere reputare resa residente responso restauro rete retina retorica " +
    "rettifica revocato riassunto ribadire ribelle ribrezzo ricarica ricco ricevere riciclato ricordo ricreduto " +
    "ridicolo ridurre rifasare riflesso riforma rifugio rigare rigettato righello rilassato rilevato rimanere " +
    "rimbalzo rimedio rimorchio rinascita rincaro rinforzo rinnovo rinomato rinsavito rintocco rinuncia rinvenire " +
    "riparato ripetuto ripieno riportare ripresa ripulire risata rischio riserva risibile riso rispetto ristoro " +
    "risultato risvolto ritardo ritegno ritmico ritrovo riunione riva riverso rivincita rivolto rizoma roba " +
    "robotico robusto roccia roco rodaggio rodere roditore rogito rollio romantico rompere ronzio rosolare rospo " +
    "rotante rotondo rotula rovescio rubizzo rubrica ruga rullino rumine rumoroso ruolo rupe russare rustico " +
    "sabato sabbiare sabotato sagoma salasso saldatura salgemma salivare salmone salone saltare saluto salvo " +
    "sapere sapido saporito saraceno sarcasmo sarto sassoso satellite satira satollo saturno savana savio saziato " +
    "sbadiglio sbalzo sbancato sbarra sbattere sbavare sbendare sbirciare sbloccato sbocciato sbrinare sbruffone " +
    "sbuffare scabroso scadenza scala scambiare scandalo scapola scarso scatenare scavato scelto scenico scettro " +
    "scheda schiena sciarpa scienza scindere scippo sciroppo scivolo sclerare scodella scolpito scomparto " +
    "sconforto scoprire scorta scossone scozzese scriba scrollare scrutinio scuderia scultore scuola scuro " +
    "scusare sdebitare sdoganare seccatura secondo sedano seggiola segnalato segregato seguito selciato selettivo " +
    "sella selvaggio semaforo sembrare seme seminato sempre senso sentire sepolto sequenza serata serbato sereno " +
    "serio serpente serraglio servire sestina setola settimana sfacelo sfaldare sfamato sfarzoso sfaticato sfera " +
    "sfida sfilato sfinge sfocato sfoderare sfogo sfoltire sforzato sfratto sfruttato sfuggito sfumare sfuso " +
    "sgabello sgarbato sgonfiare sgorbio sgrassato sguardo sibilo siccome sierra sigla signore silenzio sillaba " +
    "simbolo simpatico simulato sinfonia singolo sinistro sino sintesi sinusoide sipario sisma sistole situato " +
    "slitta slogatura sloveno smarrito smemorato smentito smeraldo smilzo smontare smottato smussato snellire " +
    "snervato snodo sobbalzo sobrio soccorso sociale sodale soffitto sogno soldato solenne solido sollazzo solo " +
    "solubile solvente somatico somma sonda sonetto sonnifero sopire soppeso sopra sorgere sorpasso sorriso sorso " +
    "sorteggio sorvolato sospiro sosta sottile spada spalla spargere spatola spavento spazzola specie spedire " +
    "spegnere spelatura speranza spessore spettrale spezzato spia spigoloso spillato spinoso spirale splendido " +
    "sportivo sposo spranga sprecare spronato spruzzo spuntino squillo sradicare srotolato stabile stacco staffa " +
    "stagnare stampato stantio starnuto stasera statuto stelo steppa sterzo stiletto stima stirpe stivale " +
    "stizzoso stonato storico strappo stregato stridulo strozzare strutto stuccare stufo stupendo subentro " +
    "succoso sudore suggerito sugo sultano suonare superbo supporto surgelato surrogato sussurro sutura svagare " +
    "svedese sveglio svelare svenuto svezia sviluppo svista svizzera svolta svuotare tabacco tabulato tacciare " +
    "taciturno tale talismano tampone tannino tara tardivo targato tariffa tarpare tartaruga tasto tattico " +
    "taverna tavolata tazza teca tecnico telefono temerario tempo temuto tendone tenero tensione tentacolo " +
    "teorema terme terrazzo terzetto tesi tesserato testato tetro tettoia tifare tigella timbro tinto tipico " +
    "tipografo tiraggio tiro titanio titolo titubante tizio tizzone toccare tollerare tolto tombola tomo tonfo " +
    "tonsilla topazio topologia toppa torba tornare torrone tortora toscano tossire tostatura totano trabocco " +
    "trachea trafila tragedia tralcio tramonto transito trapano trarre trasloco trattato trave treccia tremolio " +
    "trespolo tributo tricheco trifoglio trillo trincea trio tristezza triturato trivella tromba trono troppo " +
    "trottola trovare truccato tubatura tuffato tulipano tumulto tunisia turbare turchino tuta tutela ubicato " +
    "uccello uccisore udire uditivo uffa ufficio uguale ulisse ultimato umano umile umorismo uncinetto ungere " +
    "ungherese unicorno unificato unisono unitario unte uovo upupa uragano urgenza urlo usanza usato uscito " +
    "usignolo usuraio utensile utilizzo utopia vacante vaccinato vagabondo vagliato valanga valgo valico valletta " +
    "valoroso valutare valvola vampata vangare vanitoso vano vantaggio vanvera vapore varano varcato variante " +
    "vasca vedetta vedova veduto vegetale veicolo velcro velina velluto veloce venato vendemmia vento verace " +
    "verbale vergogna verifica vero verruca verticale vescica vessillo vestale veterano vetrina vetusto viandante " +
    "vibrante vicenda vichingo vicinanza vidimare vigilia vigneto vigore vile villano vimini vincitore viola " +
    "vipera virgola virologo virulento viscoso visione vispo vissuto visura vita vitello vittima vivanda vivido " +
    "viziare voce voga volatile volere volpe voragine vulcano zampogna zanna zappato zattera zavorra zefiro " +
    "zelante zelo zenzero zerbino zibetto zinco zircone zitto zolla zotico zucchero zufolo zulu zuppa"

/** Portuguese: SHA-256 of the published file 2685e9c1... */
internal const val BIP39_PORTUGUESE: String =
    "abacate abaixo abalar abater abduzir abelha aberto abismo abotoar abranger abreviar abrigar abrupto absinto " +
    "absoluto absurdo abutre acabado acalmar acampar acanhar acaso aceitar acelerar acenar acervo acessar acetona " +
    "achatar acidez acima acionado acirrar aclamar aclive acolhida acomodar acoplar acordar acumular acusador " +
    "adaptar adega adentro adepto adequar aderente adesivo adeus adiante aditivo adjetivo adjunto admirar adorar " +
    "adquirir adubo adverso advogado aeronave afastar aferir afetivo afinador afivelar aflito afluente afrontar " +
    "agachar agarrar agasalho agenciar agilizar agiota agitado agora agradar agreste agrupar aguardar agulha " +
    "ajoelhar ajudar ajustar alameda alarme alastrar alavanca albergue albino alcatra aldeia alecrim alegria " +
    "alertar alface alfinete algum alheio aliar alicate alienar alinhar aliviar almofada alocar alpiste alterar " +
    "altitude alucinar alugar aluno alusivo alvo amaciar amador amarelo amassar ambas ambiente ameixa amenizar " +
    "amido amistoso amizade amolador amontoar amoroso amostra amparar ampliar ampola anagrama analisar anarquia " +
    "anatomia andaime anel anexo angular animar anjo anomalia anotado ansioso anterior anuidade anunciar anzol " +
    "apagador apalpar apanhado apego apelido apertada apesar apetite apito aplauso aplicada apoio apontar aposta " +
    "aprendiz aprovar aquecer arame aranha arara arcada ardente areia arejar arenito aresta argiloso argola arma " +
    "arquivo arraial arrebate arriscar arroba arrumar arsenal arterial artigo arvoredo asfaltar asilado aspirar " +
    "assador assinar assoalho assunto astral atacado atadura atalho atarefar atear atender aterro ateu atingir " +
    "atirador ativo atoleiro atracar atrevido atriz atual atum auditor aumentar aura aurora autismo autoria " +
    "autuar avaliar avante avaria avental avesso aviador avisar avulso axila azarar azedo azeite azulejo babar " +
    "babosa bacalhau bacharel bacia bagagem baiano bailar baioneta bairro baixista bajular baleia baliza balsa " +
    "banal bandeira banho banir banquete barato barbado baronesa barraca barulho baseado bastante batata batedor " +
    "batida batom batucar baunilha beber beijo beirada beisebol beldade beleza belga beliscar bendito bengala " +
    "benzer berimbau berlinda berro besouro bexiga bezerro bico bicudo bienal bifocal bifurcar bigorna bilhete " +
    "bimestre bimotor biologia biombo biosfera bipolar birrento biscoito bisneto bispo bissexto bitola bizarro " +
    "blindado bloco bloquear boato bobagem bocado bocejo bochecha boicotar bolada boletim bolha bolo bombeiro " +
    "bonde boneco bonita borbulha borda boreal borracha bovino boxeador branco brasa braveza breu briga brilho " +
    "brincar broa brochura bronzear broto bruxo bucha budismo bufar bule buraco busca busto buzina cabana cabelo " +
    "cabide cabo cabrito cacau cacetada cachorro cacique cadastro cadeado cafezal caiaque caipira caixote cajado " +
    "caju calafrio calcular caldeira calibrar calmante calota camada cambista camisa camomila campanha camuflar " +
    "canavial cancelar caneta canguru canhoto canivete canoa cansado cantar canudo capacho capela capinar capotar " +
    "capricho captador capuz caracol carbono cardeal careca carimbar carneiro carpete carreira cartaz carvalho " +
    "casaco casca casebre castelo casulo catarata cativar caule causador cautelar cavalo caverna cebola cedilha " +
    "cegonha celebrar celular cenoura censo centeio cercar cerrado certeiro cerveja cetim cevada chacota chaleira " +
    "chamado chapada charme chatice chave chefe chegada cheiro cheque chicote chifre chinelo chocalho chover " +
    "chumbo chutar chuva cicatriz ciclone cidade cidreira ciente cigana cimento cinto cinza ciranda circuito " +
    "cirurgia citar clareza clero clicar clone clube coado coagir cobaia cobertor cobrar cocada coelho coentro " +
    "coeso cogumelo coibir coifa coiote colar coleira colher colidir colmeia colono coluna comando combinar " +
    "comentar comitiva comover complexo comum concha condor conectar confuso congelar conhecer conjugar consumir " +
    "contrato convite cooperar copeiro copiador copo coquetel coragem cordial corneta coronha corporal correio " +
    "cortejo coruja corvo cosseno costela cotonete couro couve covil cozinha cratera cravo creche credor creme " +
    "crer crespo criada criminal crioulo crise criticar crosta crua cruzeiro cubano cueca cuidado cujo culatra " +
    "culminar culpar cultura cumprir cunhado cupido curativo curral cursar curto cuspir custear cutelo damasco " +
    "datar debater debitar deboche debulhar decalque decimal declive decote decretar dedal dedicado deduzir " +
    "defesa defumar degelo degrau degustar deitado deixar delator delegado delinear delonga demanda demitir " +
    "demolido dentista depenado depilar depois depressa depurar deriva derramar desafio desbotar descanso desenho " +
    "desfiado desgaste desigual deslize desmamar desova despesa destaque desviar detalhar detentor detonar " +
    "detrito deusa dever devido devotado dezena diagrama dialeto didata difuso digitar dilatado diluente diminuir " +
    "dinastia dinheiro diocese direto discreta disfarce disparo disquete dissipar distante ditador diurno diverso " +
    "divisor divulgar dizer dobrador dolorido domador dominado donativo donzela dormente dorsal dosagem dourado " +
    "doutor drenagem drible drogaria duelar duende dueto duplo duquesa durante duvidoso eclodir ecoar ecologia " +
    "edificar edital educado efeito efetivar ejetar elaborar eleger eleitor elenco elevador eliminar elogiar " +
    "embargo embolado embrulho embutido emenda emergir emissor empatia empenho empinado empolgar emprego empurrar " +
    "emulador encaixe encenado enchente encontro endeusar endossar enfaixar enfeite enfim engajado engenho " +
    "englobar engomado engraxar enguia enjoar enlatar enquanto enraizar enrolado enrugar ensaio enseada ensino " +
    "ensopado entanto enteado entidade entortar entrada entulho envergar enviado envolver enxame enxerto enxofre " +
    "enxuto epiderme equipar ereto erguido errata erva ervilha esbanjar esbelto escama escola escrita escuta " +
    "esfinge esfolar esfregar esfumado esgrima esmalte espanto espelho espiga esponja espreita espumar esquerda " +
    "estaca esteira esticar estofado estrela estudo esvaziar etanol etiqueta euforia europeu evacuar evaporar " +
    "evasivo eventual evidente evoluir exagero exalar examinar exato exausto excesso excitar exclamar executar " +
    "exemplo exibir exigente exonerar expandir expelir expirar explanar exposto expresso expulsar externo extinto " +
    "extrato fabricar fabuloso faceta facial fada fadiga faixa falar falta familiar fandango fanfarra fantoche " +
    "fardado farelo farinha farofa farpa fartura fatia fator favorita faxina fazenda fechado feijoada feirante " +
    "felino feminino fenda feno fera feriado ferrugem ferver festejar fetal feudal fiapo fibrose ficar ficheiro " +
    "figurado fileira filho filme filtrar firmeza fisgada fissura fita fivela fixador fixo flacidez flamingo " +
    "flanela flechada flora flutuar fluxo focal focinho fofocar fogo foguete foice folgado folheto forjar formiga " +
    "forno forte fosco fossa fragata fralda frango frasco fraterno freira frente fretar frieza friso fritura " +
    "fronha frustrar fruteira fugir fulano fuligem fundar fungo funil furador furioso futebol gabarito gabinete " +
    "gado gaiato gaiola gaivota galega galho galinha galocha ganhar garagem garfo gargalo garimpo garoupa garrafa " +
    "gasoduto gasto gata gatilho gaveta gazela gelado geleia gelo gemada gemer gemido generoso gengiva genial " +
    "genoma genro geologia gerador germinar gesso gestor ginasta gincana gingado girafa girino glacial glicose " +
    "global glorioso goela goiaba golfe golpear gordura gorjeta gorro gostoso goteira governar gracejo gradual " +
    "grafite gralha grampo granada gratuito graveto graxa grego grelhar greve grilo grisalho gritaria grosso " +
    "grotesco grudado grunhido gruta guache guarani guaxinim guerrear guiar guincho guisado gula guloso guru " +
    "habitar harmonia haste haver hectare herdar heresia hesitar hiato hibernar hidratar hiena hino hipismo " +
    "hipnose hipoteca hoje holofote homem honesto honrado hormonal hospedar humorado iate ideia idoso ignorado " +
    "igreja iguana ileso ilha iludido iluminar ilustrar imagem imediato imenso imersivo iminente imitador imortal " +
    "impacto impedir implante impor imprensa impune imunizar inalador inapto inativo incenso inchar incidir " +
    "incluir incolor indeciso indireto indutor ineficaz inerente infantil infestar infinito inflamar informal " +
    "infrator ingerir inibido inicial inimigo injetar inocente inodoro inovador inox inquieto inscrito inseto " +
    "insistir inspetor instalar insulto intacto integral intimar intocado intriga invasor inverno invicto invocar " +
    "iogurte iraniano ironizar irreal irritado isca isento isolado isqueiro italiano janeiro jangada janta " +
    "jararaca jardim jarro jasmim jato javali jazida jejum joaninha joelhada jogador joia jornal jorrar jovem " +
    "juba judeu judoca juiz julgador julho jurado jurista juro justa labareda laboral lacre lactante ladrilho " +
    "lagarta lagoa laje lamber lamentar laminar lampejo lanche lapidar lapso laranja lareira largura lasanha " +
    "lastro lateral latido lavanda lavoura lavrador laxante lazer lealdade lebre legado legendar legista leigo " +
    "leiloar leitura lembrete leme lenhador lentilha leoa lesma leste letivo letreiro levar leveza levitar " +
    "liberal libido liderar ligar ligeiro limitar limoeiro limpador linda linear linhagem liquidez listagem " +
    "lisura litoral livro lixa lixeira locador locutor lojista lombo lona longe lontra lorde lotado loteria " +
    "loucura lousa louvar luar lucidez lucro luneta lustre lutador luva macaco macete machado macio madeira " +
    "madrinha magnata magreza maior mais malandro malha malote maluco mamilo mamoeiro mamute manada mancha " +
    "mandato manequim manhoso manivela manobrar mansa manter manusear mapeado maquinar marcador maresia marfim " +
    "margem marinho marmita maroto marquise marreco martelo marujo mascote masmorra massagem mastigar matagal " +
    "materno matinal matutar maxilar medalha medida medusa megafone meiga melancia melhor membro memorial menino " +
    "menos mensagem mental merecer mergulho mesada mesclar mesmo mesquita mestre metade meteoro metragem mexer " +
    "mexicano micro migalha migrar milagre milenar milhar mimado minerar minhoca ministro minoria miolo mirante " +
    "mirtilo misturar mocidade moderno modular moeda moer moinho moita moldura moleza molho molinete molusco " +
    "montanha moqueca morango morcego mordomo morena mosaico mosquete mostarda motel motim moto motriz muda muito " +
    "mulata mulher multar mundial munido muralha murcho muscular museu musical nacional nadador naja namoro " +
    "narina narrado nascer nativa natureza navalha navegar navio neblina nebuloso negativa negociar negrito " +
    "nervoso neta neural nevasca nevoeiro ninar ninho nitidez nivelar nobreza noite noiva nomear nominal nordeste " +
    "nortear notar noticiar noturno novelo novilho novo nublado nudez numeral nupcial nutrir nuvem obcecado " +
    "obedecer objetivo obrigado obscuro obstetra obter obturar ocidente ocioso ocorrer oculista ocupado ofegante " +
    "ofensiva oferenda oficina ofuscado ogiva olaria oleoso olhar oliveira ombro omelete omisso omitir ondulado " +
    "oneroso ontem opcional operador oponente oportuno oposto orar orbitar ordem ordinal orfanato orgasmo orgulho " +
    "oriental origem oriundo orla ortodoxo orvalho oscilar ossada osso ostentar otimismo ousadia outono outubro " +
    "ouvido ovelha ovular oxidar oxigenar pacato paciente pacote pactuar padaria padrinho pagar pagode painel " +
    "pairar paisagem palavra palestra palheta palito palmada palpitar pancada panela panfleto panqueca pantanal " +
    "papagaio papelada papiro parafina parcial pardal parede partida pasmo passado pastel patamar patente patinar " +
    "patrono paulada pausar peculiar pedalar pedestre pediatra pedra pegada peitoral peixe pele pelicano penca " +
    "pendurar peneira penhasco pensador pente perceber perfeito pergunta perito permitir perna perplexo persiana " +
    "pertence peruca pescado pesquisa pessoa petiscar piada picado piedade pigmento pilastra pilhado pilotar " +
    "pimenta pincel pinguim pinha pinote pintar pioneiro pipoca piquete piranha pires pirueta piscar pistola " +
    "pitanga pivete planta plaqueta platina plebeu plumagem pluvial pneu poda poeira poetisa polegada policiar " +
    "poluente polvilho pomar pomba ponderar pontaria populoso porta possuir postal pote poupar pouso povoar praia " +
    "prancha prato praxe prece predador prefeito premiar prensar preparar presilha pretexto prevenir prezar " +
    "primata princesa prisma privado processo produto profeta proibido projeto prometer propagar prosa protetor " +
    "provador publicar pudim pular pulmonar pulseira punhal punir pupilo pureza puxador quadra quantia quarto " +
    "quase quebrar queda queijo quente querido quimono quina quiosque rabanada rabisco rachar racionar radial " +
    "raiar rainha raio raiva rajada ralado ramal ranger ranhura rapadura rapel rapidez raposa raquete raridade " +
    "rasante rascunho rasgar raspador rasteira rasurar ratazana ratoeira realeza reanimar reaver rebaixar rebelde " +
    "rebolar recado recente recheio recibo recordar recrutar recuar rede redimir redonda reduzida reenvio refinar " +
    "refletir refogar refresco refugiar regalia regime regra reinado reitor rejeitar relativo remador remendo " +
    "remorso renovado reparo repelir repleto repolho represa repudiar requerer resenha resfriar resgatar residir " +
    "resolver respeito ressaca restante resumir retalho reter retirar retomada retratar revelar revisor revolta " +
    "riacho rica rigidez rigoroso rimar ringue risada risco risonho robalo rochedo rodada rodeio rodovia roedor " +
    "roleta romano roncar rosado roseira rosto rota roteiro rotina rotular rouco roupa roxo rubro rugido rugoso " +
    "ruivo rumo rupestre russo sabor saciar sacola sacudir sadio safira saga sagrada saibro salada saleiro " +
    "salgado saliva salpicar salsicha saltar salvador sambar samurai sanar sanfona sangue sanidade sapato sarda " +
    "sargento sarjeta saturar saudade saxofone sazonal secar secular seda sedento sediado sedoso sedutor segmento " +
    "segredo segundo seiva seleto selvagem semanal semente senador senhor sensual sentado separado sereia seringa " +
    "serra servo setembro setor sigilo silhueta silicone simetria simpatia simular sinal sincero singular sinopse " +
    "sintonia sirene siri situado soberano sobra socorro sogro soja solda soletrar solteiro sombrio sonata sondar " +
    "sonegar sonhador sono soprano soquete sorrir sorteio sossego sotaque soterrar sovado sozinho suavizar subida " +
    "submerso subsolo subtrair sucata sucesso suco sudeste sufixo sugador sugerir sujeito sulfato sumir suor " +
    "superior suplicar suposto suprimir surdina surfista surpresa surreal surtir suspiro sustento tabela tablete " +
    "tabuada tacho tagarela talher talo talvez tamanho tamborim tampa tangente tanto tapar tapioca tardio tarefa " +
    "tarja tarraxa tatuagem taurino taxativo taxista teatral tecer tecido teclado tedioso teia teimar telefone " +
    "telhado tempero tenente tensor tentar termal terno terreno tese tesoura testado teto textura texugo tiara " +
    "tigela tijolo timbrar timidez tingido tinteiro tiragem titular toalha tocha tolerar tolice tomada tomilho " +
    "tonel tontura topete tora torcido torneio torque torrada torto tostar touca toupeira toxina trabalho " +
    "tracejar tradutor trafegar trajeto trama trancar trapo traseiro tratador travar treino tremer trepidar trevo " +
    "triagem tribo triciclo tridente trilogia trindade triplo triturar triunfal trocar trombeta trova trunfo " +
    "truque tubular tucano tudo tulipa tupi turbo turma turquesa tutelar tutorial uivar umbigo unha unidade " +
    "uniforme urologia urso urtiga urubu usado usina usufruir vacina vadiar vagaroso vaidoso vala valente " +
    "validade valores vantagem vaqueiro varanda vareta varrer vascular vasilha vassoura vazar vazio veado vedar " +
    "vegetar veicular veleiro velhice veludo vencedor vendaval venerar ventre verbal verdade vereador vergonha " +
    "vermelho verniz versar vertente vespa vestido vetorial viaduto viagem viajar viatura vibrador videira " +
    "vidraria viela viga vigente vigiar vigorar vilarejo vinco vinheta vinil violeta virada virtude visitar visto " +
    "vitral viveiro vizinho voador voar vogal volante voleibol voltagem volumoso vontade vulto vuvuzela xadrez " +
    "xarope xeque xeretar xerife xingar zangado zarpar zebu zelador zombar zoologia zumbido"

/** Spanish: SHA-256 of the published file 46846a5a... */
internal const val BIP39_SPANISH: String =
    "a\u0301baco abdomen abeja abierto abogado abono aborto abrazo abrir abuelo abuso acabar academia acceso " +
    "accio\u0301n aceite acelga acento aceptar a\u0301cido aclarar acne\u0301 acoger acoso activo acto actriz " +
    "actuar acudir acuerdo acusar adicto admitir adoptar adorno aduana adulto ae\u0301reo afectar aficio\u0301n " +
    "afinar afirmar a\u0301gil agitar agoni\u0301a agosto agotar agregar agrio agua agudo a\u0301guila aguja " +
    "ahogo ahorro aire aislar ajedrez ajeno ajuste alacra\u0301n alambre alarma alba a\u0301lbum alcalde aldea " +
    "alegre alejar alerta aleta alfiler alga algodo\u0301n aliado aliento alivio alma almeja almi\u0301bar altar " +
    "alteza altivo alto altura alumno alzar amable amante amapola amargo amasar a\u0301mbar a\u0301mbito ameno " +
    "amigo amistad amor amparo amplio ancho anciano ancla andar ande\u0301n anemia a\u0301ngulo anillo " +
    "a\u0301nimo ani\u0301s anotar antena antiguo antojo anual anular anuncio an\u0303adir an\u0303ejo an\u0303o " +
    "apagar aparato apetito apio aplicar apodo aporte apoyo aprender aprobar apuesta apuro arado aran\u0303a arar " +
    "a\u0301rbitro a\u0301rbol arbusto archivo arco arder ardilla arduo a\u0301rea a\u0301rido aries " +
    "armoni\u0301a arne\u0301s aroma arpa arpo\u0301n arreglo arroz arruga arte artista asa asado asalto ascenso " +
    "asegurar aseo asesor asiento asilo asistir asno asombro a\u0301spero astilla astro astuto asumir asunto " +
    "atajo ataque atar atento ateo a\u0301tico atleta a\u0301tomo atraer atroz atu\u0301n audaz audio auge aula " +
    "aumento ausente autor aval avance avaro ave avellana avena avestruz avio\u0301n aviso ayer ayuda ayuno " +
    "azafra\u0301n azar azote azu\u0301car azufre azul baba babor bache bahi\u0301a baile bajar balanza " +
    "balco\u0301n balde bambu\u0301 banco banda ban\u0303o barba barco barniz barro ba\u0301scula basto\u0301n " +
    "basura batalla bateri\u0301a batir batuta bau\u0301l bazar bebe\u0301 bebida bello besar beso bestia bicho " +
    "bien bingo blanco bloque blusa boa bobina bobo boca bocina boda bodega boina bola bolero bolsa bomba bondad " +
    "bonito bono bonsa\u0301i borde borrar bosque bote boti\u0301n bo\u0301veda bozal bravo brazo brecha breve " +
    "brillo brinco brisa broca broma bronce brote bruja brusco bruto buceo bucle bueno buey bufanda bufo\u0301n " +
    "bu\u0301ho buitre bulto burbuja burla burro buscar butaca buzo\u0301n caballo cabeza cabina cabra cacao " +
    "cada\u0301ver cadena caer cafe\u0301 cai\u0301da caima\u0301n caja cajo\u0301n cal calamar calcio caldo " +
    "calidad calle calma calor calvo cama cambio camello camino campo ca\u0301ncer candil canela canguro canica " +
    "canto can\u0303a can\u0303o\u0301n caoba caos capaz capita\u0301n capote captar capucha cara carbo\u0301n " +
    "ca\u0301rcel careta carga carin\u0303o carne carpeta carro carta casa casco casero caspa castor catorce " +
    "catre caudal causa cazo cebolla ceder cedro celda ce\u0301lebre celoso ce\u0301lula cemento ceniza centro " +
    "cerca cerdo cereza cero cerrar certeza ce\u0301sped cetro chacal chaleco champu\u0301 chancla chapa charla " +
    "chico chiste chivo choque choza chuleta chupar ciclo\u0301n ciego cielo cien cierto cifra cigarro cima cinco " +
    "cine cinta cipre\u0301s circo ciruela cisne cita ciudad clamor clan claro clase clave cliente clima " +
    "cli\u0301nica cobre coccio\u0301n cochino cocina coco co\u0301digo codo cofre coger cohete coji\u0301n cojo " +
    "cola colcha colegio colgar colina collar colmo columna combate comer comida co\u0301modo compra conde conejo " +
    "conga conocer consejo contar copa copia corazo\u0301n corbata corcho cordo\u0301n corona correr coser cosmos " +
    "costa cra\u0301neo cra\u0301ter crear crecer crei\u0301do crema cri\u0301a crimen cripta crisis cromo " +
    "cro\u0301nica croqueta crudo cruz cuadro cuarto cuatro cubo cubrir cuchara cuello cuento cuerda cuesta cueva " +
    "cuidar culebra culpa culto cumbre cumplir cuna cuneta cuota cupo\u0301n cu\u0301pula curar curioso curso " +
    "curva cutis dama danza dar dardo da\u0301til deber de\u0301bil de\u0301cada decir dedo defensa definir dejar " +
    "delfi\u0301n delgado delito demora denso dental deporte derecho derrota desayuno deseo desfile desnudo " +
    "destino desvi\u0301o detalle detener deuda di\u0301a diablo diadema diamante diana diario dibujo dictar " +
    "diente dieta diez difi\u0301cil digno dilema diluir dinero directo dirigir disco disen\u0303o disfraz diva " +
    "divino doble doce dolor domingo don donar dorado dormir dorso dos dosis drago\u0301n droga ducha duda duelo " +
    "duen\u0303o dulce du\u0301o duque durar dureza duro e\u0301bano ebrio echar eco ecuador edad edicio\u0301n " +
    "edificio editor educar efecto eficaz eje ejemplo elefante elegir elemento elevar elipse e\u0301lite elixir " +
    "elogio eludir embudo emitir emocio\u0301n empate empen\u0303o empleo empresa enano encargo enchufe " +
    "enci\u0301a enemigo enero enfado enfermo engan\u0303o enigma enlace enorme enredo ensayo ensen\u0303ar " +
    "entero entrar envase envi\u0301o e\u0301poca equipo erizo escala escena escolar escribir escudo esencia " +
    "esfera esfuerzo espada espejo espi\u0301a esposa espuma esqui\u0301 estar este estilo estufa etapa eterno " +
    "e\u0301tica etnia evadir evaluar evento evitar exacto examen exceso excusa exento exigir exilio existir " +
    "e\u0301xito experto explicar exponer extremo fa\u0301brica fa\u0301bula fachada fa\u0301cil factor faena " +
    "faja falda fallo falso faltar fama familia famoso farao\u0301n farmacia farol farsa fase fatiga fauna favor " +
    "fax febrero fecha feliz feo feria feroz fe\u0301rtil fervor festi\u0301n fiable fianza fiar fibra " +
    "ficcio\u0301n ficha fideo fiebre fiel fiera fiesta figura fijar fijo fila filete filial filtro fin finca " +
    "fingir finito firma flaco flauta flecha flor flota fluir flujo flu\u0301or fobia foca fogata fogo\u0301n " +
    "folio folleto fondo forma forro fortuna forzar fosa foto fracaso fra\u0301gil franja frase fraude " +
    "frei\u0301r freno fresa fri\u0301o frito fruta fuego fuente fuerza fuga fumar funcio\u0301n funda " +
    "furgo\u0301n furia fusil fu\u0301tbol futuro gacela gafas gaita gajo gala galeri\u0301a gallo gamba ganar " +
    "gancho ganga ganso garaje garza gasolina gastar gato gavila\u0301n gemelo gemir gen ge\u0301nero genio gente " +
    "geranio gerente germen gesto gigante gimnasio girar giro glaciar globo gloria gol golfo goloso golpe goma " +
    "gordo gorila gorra gota goteo gozar grada gra\u0301fico grano grasa gratis grave grieta grillo gripe gris " +
    "grito grosor gru\u0301a grueso grumo grupo guante guapo guardia guerra gui\u0301a guin\u0303o guion guiso " +
    "guitarra gusano gustar haber ha\u0301bil hablar hacer hacha hada hallar hamaca harina haz hazan\u0303a " +
    "hebilla hebra hecho helado helio hembra herir hermano he\u0301roe hervir hielo hierro hi\u0301gado higiene " +
    "hijo himno historia hocico hogar hoguera hoja hombre hongo honor honra hora hormiga horno hostil hoyo hueco " +
    "huelga huerta hueso huevo huida huir humano hu\u0301medo humilde humo hundir huraca\u0301n hurto icono ideal " +
    "idioma i\u0301dolo iglesia iglu\u0301 igual ilegal ilusio\u0301n imagen ima\u0301n imitar impar imperio " +
    "imponer impulso incapaz i\u0301ndice inerte infiel informe ingenio inicio inmenso inmune innato insecto " +
    "instante intere\u0301s i\u0301ntimo intuir inu\u0301til invierno ira iris ironi\u0301a isla islote " +
    "jabali\u0301 jabo\u0301n jamo\u0301n jarabe jardi\u0301n jarra jaula jazmi\u0301n jefe jeringa jinete " +
    "jornada joroba joven joya juerga jueves juez jugador jugo juguete juicio junco jungla junio juntar " +
    "ju\u0301piter jurar justo juvenil juzgar kilo koala labio lacio lacra lado ladro\u0301n lagarto " +
    "la\u0301grima laguna laico lamer la\u0301mina la\u0301mpara lana lancha langosta lanza la\u0301piz largo " +
    "larva la\u0301stima lata la\u0301tex latir laurel lavar lazo leal leccio\u0301n leche lector leer " +
    "legio\u0301n legumbre lejano lengua lento len\u0303a leo\u0301n leopardo lesio\u0301n letal letra leve " +
    "leyenda libertad libro licor li\u0301der lidiar lienzo liga ligero lima li\u0301mite limo\u0301n limpio " +
    "lince lindo li\u0301nea lingote lino linterna li\u0301quido liso lista litera litio litro llaga llama llanto " +
    "llave llegar llenar llevar llorar llover lluvia lobo locio\u0301n loco locura lo\u0301gica logro lombriz " +
    "lomo lonja lote lucha lucir lugar lujo luna lunes lupa lustro luto luz maceta macho madera madre maduro " +
    "maestro mafia magia mago mai\u0301z maldad maleta malla malo mama\u0301 mambo mamut manco mando manejar " +
    "manga maniqui\u0301 manjar mano manso manta man\u0303ana mapa ma\u0301quina mar marco marea marfil margen " +
    "marido ma\u0301rmol marro\u0301n martes marzo masa ma\u0301scara masivo matar materia matiz matriz " +
    "ma\u0301ximo mayor mazorca mecha medalla medio me\u0301dula mejilla mejor melena melo\u0301n memoria menor " +
    "mensaje mente menu\u0301 mercado merengue me\u0301rito mes meso\u0301n meta meter me\u0301todo metro mezcla " +
    "miedo miel miembro miga mil milagro militar millo\u0301n mimo mina minero mi\u0301nimo minuto miope mirar " +
    "misa miseria misil mismo mitad mito mochila mocio\u0301n moda modelo moho mojar molde moler molino momento " +
    "momia monarca moneda monja monto mon\u0303o morada morder moreno morir morro morsa mortal mosca mostrar " +
    "motivo mover mo\u0301vil mozo mucho mudar mueble muela muerte muestra mugre mujer mula muleta multa mundo " +
    "mun\u0303eca mural muro mu\u0301sculo museo musgo mu\u0301sica muslo na\u0301car nacio\u0301n nadar naipe " +
    "naranja nariz narrar nasal natal nativo natural na\u0301usea naval nave navidad necio ne\u0301ctar negar " +
    "negocio negro neo\u0301n nervio neto neutro nevar nevera nicho nido niebla nieto nin\u0303ez nin\u0303o " +
    "ni\u0301tido nivel nobleza noche no\u0301mina noria norma norte nota noticia novato novela novio nube nuca " +
    "nu\u0301cleo nudillo nudo nuera nueve nuez nulo nu\u0301mero nutria oasis obeso obispo objeto obra obrero " +
    "observar obtener obvio oca ocaso oce\u0301ano ochenta ocho ocio ocre octavo octubre oculto ocupar ocurrir " +
    "odiar odio odisea oeste ofensa oferta oficio ofrecer ogro oi\u0301do oi\u0301r ojo ola oleada olfato olivo " +
    "olla olmo olor olvido ombligo onda onza opaco opcio\u0301n o\u0301pera opinar oponer optar o\u0301ptica " +
    "opuesto oracio\u0301n orador oral o\u0301rbita orca orden oreja o\u0301rgano orgi\u0301a orgullo oriente " +
    "origen orilla oro orquesta oruga osadi\u0301a oscuro osezno oso ostra oton\u0303o otro oveja o\u0301vulo " +
    "o\u0301xido oxi\u0301geno oyente ozono pacto padre paella pa\u0301gina pago pai\u0301s pa\u0301jaro palabra " +
    "palco paleta pa\u0301lido palma paloma palpar pan panal pa\u0301nico pantera pan\u0303uelo papa\u0301 papel " +
    "papilla paquete parar parcela pared parir paro pa\u0301rpado parque pa\u0301rrafo parte pasar paseo " +
    "pasio\u0301n paso pasta pata patio patria pausa pauta pavo payaso peato\u0301n pecado pecera pecho pedal " +
    "pedir pegar peine pelar peldan\u0303o pelea peligro pellejo pelo peluca pena pensar pen\u0303o\u0301n " +
    "peo\u0301n peor pepino pequen\u0303o pera percha perder pereza perfil perico perla permiso perro persona " +
    "pesa pesca pe\u0301simo pestan\u0303a pe\u0301talo petro\u0301leo pez pezun\u0303a picar picho\u0301n pie " +
    "piedra pierna pieza pijama pilar piloto pimienta pino pintor pinza pin\u0303a piojo pipa pirata pisar " +
    "piscina piso pista pito\u0301n pizca placa plan plata playa plaza pleito pleno plomo pluma plural pobre poco " +
    "poder podio poema poesi\u0301a poeta polen polici\u0301a pollo polvo pomada pomelo pomo pompa poner " +
    "porcio\u0301n portal posada poseer posible poste potencia potro pozo prado precoz pregunta premio prensa " +
    "preso previo primo pri\u0301ncipe prisio\u0301n privar proa probar proceso producto proeza profesor programa " +
    "prole promesa pronto propio pro\u0301ximo prueba pu\u0301blico puchero pudor pueblo puerta puesto pulga " +
    "pulir pulmo\u0301n pulpo pulso puma punto pun\u0303al pun\u0303o pupa pupila pure\u0301 quedar queja quemar " +
    "querer queso quieto qui\u0301mica quince quitar ra\u0301bano rabia rabo racio\u0301n radical rai\u0301z rama " +
    "rampa rancho rango rapaz ra\u0301pido rapto rasgo raspa rato rayo raza razo\u0301n reaccio\u0301n realidad " +
    "reban\u0303o rebote recaer receta rechazo recoger recreo recto recurso red redondo reducir reflejo reforma " +
    "refra\u0301n refugio regalo regir regla regreso rehe\u0301n reino rei\u0301r reja relato relevo relieve " +
    "relleno reloj remar remedio remo rencor rendir renta reparto repetir reposo reptil res rescate resina " +
    "respeto resto resumen retiro retorno retrato reunir reve\u0301s revista rey rezar rico riego rienda riesgo " +
    "rifa ri\u0301gido rigor rinco\u0301n rin\u0303o\u0301n ri\u0301o riqueza risa ritmo rito rizo roble roce " +
    "rociar rodar rodeo rodilla roer rojizo rojo romero romper ron ronco ronda ropa ropero rosa rosca rostro " +
    "rotar rubi\u0301 rubor rudo rueda rugir ruido ruina ruleta rulo rumbo rumor ruptura ruta rutina sa\u0301bado " +
    "saber sabio sable sacar sagaz sagrado sala saldo salero salir salmo\u0301n salo\u0301n salsa salto salud " +
    "salvar samba sancio\u0301n sandi\u0301a sanear sangre sanidad sano santo sapo saque sardina sarte\u0301n " +
    "sastre sata\u0301n sauna saxofo\u0301n seccio\u0301n seco secreto secta sed seguir seis sello selva semana " +
    "semilla senda sensor sen\u0303al sen\u0303or separar sepia sequi\u0301a ser serie sermo\u0301n servir " +
    "sesenta sesio\u0301n seta setenta severo sexo sexto sidra siesta siete siglo signo si\u0301laba silbar " +
    "silencio silla si\u0301mbolo simio sirena sistema sitio situar sobre socio sodio sol solapa soldado soledad " +
    "so\u0301lido soltar solucio\u0301n sombra sondeo sonido sonoro sonrisa sopa soplar soporte sordo sorpresa " +
    "sorteo soste\u0301n so\u0301tano suave subir suceso sudor suegra suelo suen\u0303o suerte sufrir sujeto " +
    "sulta\u0301n sumar superar suplir suponer supremo sur surco suren\u0303o surgir susto sutil tabaco tabique " +
    "tabla tabu\u0301 taco tacto tajo talar talco talento talla talo\u0301n taman\u0303o tambor tango tanque tapa " +
    "tapete tapia tapo\u0301n taquilla tarde tarea tarifa tarjeta tarot tarro tarta tatuaje tauro taza " +
    "tazo\u0301n teatro techo tecla te\u0301cnica tejado tejer tejido tela tele\u0301fono tema temor templo tenaz " +
    "tender tener tenis tenso teori\u0301a terapia terco te\u0301rmino ternura terror tesis tesoro testigo tetera " +
    "texto tez tibio tiburo\u0301n tiempo tienda tierra tieso tigre tijera tilde timbre ti\u0301mido timo tinta " +
    "ti\u0301o ti\u0301pico tipo tira tiro\u0301n tita\u0301n ti\u0301tere ti\u0301tulo tiza toalla tobillo tocar " +
    "tocino todo toga toldo tomar tono tonto topar tope toque to\u0301rax torero tormenta torneo toro torpedo " +
    "torre torso tortuga tos tosco toser to\u0301xico trabajo tractor traer tra\u0301fico trago traje tramo " +
    "trance trato trauma trazar tre\u0301bol tregua treinta tren trepar tres tribu trigo tripa triste triunfo " +
    "trofeo trompa tronco tropa trote trozo truco trueno trufa tuberi\u0301a tubo tuerto tumba tumor tu\u0301nel " +
    "tu\u0301nica turbina turismo turno tutor ubicar u\u0301lcera umbral unidad unir universo uno untar un\u0303a " +
    "urbano urbe urgente urna usar usuario u\u0301til utopi\u0301a uva vaca vaci\u0301o vacuna vagar vago vaina " +
    "vajilla vale va\u0301lido valle valor va\u0301lvula vampiro vara variar varo\u0301n vaso vecino vector " +
    "vehi\u0301culo veinte vejez vela velero veloz vena vencer venda veneno vengar venir venta venus ver verano " +
    "verbo verde vereda verja verso verter vi\u0301a viaje vibrar vicio vi\u0301ctima vida vi\u0301deo vidrio " +
    "viejo viernes vigor vil villa vinagre vino vin\u0303edo violi\u0301n viral virgo virtud visor vi\u0301spera " +
    "vista vitamina viudo vivaz vivero vivir vivo volca\u0301n volumen volver voraz votar voto voz vuelo vulgar " +
    "yacer yate yegua yema yerno yeso yodo yoga yogur zafiro zanja zapato zarza zona zorro zumo zurdo"
