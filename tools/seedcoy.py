#!/usr/bin/env python3
# SPDX-License-Identifier: 0BSD
# Copyright (C) 2026 zivke
#
# This file alone is under the BSD Zero Clause license, unlike the rest of Seedcoy
# (GPL-3.0-or-later), so anyone can always use it to unmask a phrase, for any purpose
# (the six BIP39 word lists embedded below are BIP-0039's, under the MIT License, also free
# for any purpose; their notice is next to them):
#
# Permission to use, copy, modify, and/or distribute this software for any
# purpose with or without fee is hereby granted.
#
# THE SOFTWARE IS PROVIDED "AS IS" AND THE AUTHOR DISCLAIMS ALL WARRANTIES WITH
# REGARD TO THIS SOFTWARE INCLUDING ALL IMPLIED WARRANTIES OF MERCHANTABILITY
# AND FITNESS. IN NO EVENT SHALL THE AUTHOR BE LIABLE FOR ANY SPECIAL, DIRECT,
# INDIRECT, OR CONSEQUENTIAL DAMAGES OR ANY DAMAGES WHATSOEVER RESULTING FROM
# LOSS OF USE, DATA OR PROFITS, WHETHER IN AN ACTION OF CONTRACT, NEGLIGENCE OR
# OTHER TORTIOUS ACTION, ARISING OUT OF OR IN CONNECTION WITH THE USE OR
# PERFORMANCE OF THIS SOFTWARE.
"""
seedcoy.py - desktop companion and recovery tool for the Seedcoy app.

Masks a BIP39 seed phrase with a password into another valid BIP39 phrase of
the same length, and unmasks it back (format v2, see FORMAT.md). Self-contained: BIP39's English, Czech, French, Italian, Portuguese
and Spanish word lists and an Argon2id are embedded. Argon2id comes from
`cryptography` >= 44 if it has it, otherwise from `argon2-cffi`, otherwise from
the slow built-in code below (several minutes per run at v2).

Usage:
  python3 -I seedcoy.py mask       asks for the real phrase and the password (twice),
                                    prints the masked phrase and its check code (v2)
  python3 -I seedcoy.py unmask     asks for the masked phrase, the check code if you
                                    have it, and the password
  python3 -I seedcoy.py selftest   checks this computer's Argon2id and Feistel
                                    against a known answer
  python3 -I -S seedcoy.py apk-cert APK
                                   is this Seedcoy app file the genuine one?
  python3 -I seedcoy.py vectors    (development) rewrites vectors/ and the Kotlin
                                    test vectors; run from the repository root

  --builtin   use only the built-in Argon2id, no package

Words and the password are read without echo. The result is printed to the
terminal: run it on an offline computer you trust, and clear the terminal after.

Every password unmasks every phrase: a wrong one gives a different, valid
phrase, with no error. v2's check code (four characters, written with the
password) catches a wrong password or word; without it, check the result by
its wallet (its first address). Words can be typed without their accents.

apk-cert reads an app file (seedcoy.apk) before you install it: it prints the
file's SHA-256 and the certificate it carries, and says whether that is
Seedcoy's release certificate (exit 0) or not (exit 1: don't install it).
Standard library only, no password, nothing else read. It doesn't check the
signature: Android does, when it installs the app. The SHA-256 is the
stronger check, compared with one you trust (the heir sheet, the release page):
a seedcoy.apk.sha256 lying next to the file can be swapped with it.

    E   = BIP39 entropy of the phrase (16..32 bytes), h = len(E) / 2
    P   = NFKD(password), but two or more words of only A-Z, a-z and spaces in lower case, single-spaced
    K   = Argon2id(P as UTF-8, "seedcoy-v2-salt", t=3, m=262144 KiB, p=1, len=32)
    F_i = HMAC-SHA256(K, "seedcoy-v2-round" | len(E) | i | X)[:h]
    mask:   L, R = E[:h], E[h:];  4 times (i = 0..3): L, R = R, L ^ F_i(R);  M = L | R
    unmask: the same rounds backwards
    check code: HMAC-SHA256(K, "seedcoy-v2-check" | len(M) | M), first 20 bits,
          as 4 characters of 0123456789ABCDEFGHJKMNPQRSTVWXYZ
"""

import getpass
import hashlib
import hmac
import os
import struct
import sys
import unicodedata

class Format:
    """What a version fixes (FORMAT.md section 6): its labels and Argon2id's memory. There is one, v2 (v1 was the
    beta builds' and is withdrawn; its labels are never reused)."""

    def __init__(self, name: str, m_kib: int):
        self.name, self.m_kib = name, m_kib
        self.salt = f"seedcoy-{name}-salt".encode()
        self.round_label = f"seedcoy-{name}-round".encode()
        self.check_label = f"seedcoy-{name}-check".encode()

    def __repr__(self) -> str:
        return self.name


LANGUAGES = ("english", "czech", "french", "italian", "portuguese", "spanish")
V2 = Format("v2", 262144)
CURRENT = V2
FORMAT = CURRENT.name
ARGON_T, ARGON_P, KEY_LEN = 3, 1, 32
ROUNDS = 4
CHECK_ALPHABET = "0123456789ABCDEFGHJKMNPQRSTVWXYZ"  # Crockford's base 32: no I, L, O or U
ENTROPY_LENGTHS = (16, 20, 24, 28, 32)
WORD_COUNTS = (12, 15, 18, 21, 24)

# SPDX-SnippetBegin
# SPDX-SnippetCopyrightText: BIP-0039 authors: Marek Palatinus, Pavol Rusnak, Aaron Voisine, Sean Bowe
# SPDX-License-Identifier: MIT
#
# The BIP39 word lists, word for word bitcoin/bips bip-0039/<language>.txt: English here,
# the others after it (the test suite checks each one's SHA-256). BIP-0039 falls under
# the MIT License:
#
# Permission is hereby granted, free of charge, to any person obtaining a copy
# of this software and associated documentation files (the "Software"), to deal
# in the Software without restriction, including without limitation the rights
# to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
# copies of the Software, and to permit persons to whom the Software is
# furnished to do so, subject to the following conditions:
#
# The above copyright notice and this permission notice shall be included in all
# copies or substantial portions of the Software.
#
# THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
# IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
# FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
# AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
# LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
# OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
# SOFTWARE.
_ENGLISH = """
abandon ability able about above absent absorb abstract absurd abuse access
accident account accuse achieve acid acoustic acquire across act action actor
actress actual adapt add addict address adjust admit adult advance advice
aerobic affair afford afraid again age agent agree ahead aim air airport aisle
alarm album alcohol alert alien all alley allow almost alone alpha already also
alter always amateur amazing among amount amused analyst anchor ancient anger
angle angry animal ankle announce annual another answer antenna antique anxiety
any apart apology appear apple approve april arch arctic area arena argue arm
armed armor army around arrange arrest arrive arrow art artefact artist artwork
ask aspect assault asset assist assume asthma athlete atom attack attend
attitude attract auction audit august aunt author auto autumn average avocado
avoid awake aware away awesome awful awkward axis baby bachelor bacon badge bag
balance balcony ball bamboo banana banner bar barely bargain barrel base basic
basket battle beach bean beauty because become beef before begin behave behind
believe below belt bench benefit best betray better between beyond bicycle bid
bike bind biology bird birth bitter black blade blame blanket blast bleak bless
blind blood blossom blouse blue blur blush board boat body boil bomb bone bonus
book boost border boring borrow boss bottom bounce box boy bracket brain brand
brass brave bread breeze brick bridge brief bright bring brisk broccoli broken
bronze broom brother brown brush bubble buddy budget buffalo build bulb bulk
bullet bundle bunker burden burger burst bus business busy butter buyer buzz
cabbage cabin cable cactus cage cake call calm camera camp can canal cancel
candy cannon canoe canvas canyon capable capital captain car carbon card cargo
carpet carry cart case cash casino castle casual cat catalog catch category
cattle caught cause caution cave ceiling celery cement census century cereal
certain chair chalk champion change chaos chapter charge chase chat cheap check
cheese chef cherry chest chicken chief child chimney choice choose chronic
chuckle chunk churn cigar cinnamon circle citizen city civil claim clap clarify
claw clay clean clerk clever click client cliff climb clinic clip clock clog
close cloth cloud clown club clump cluster clutch coach coast coconut code
coffee coil coin collect color column combine come comfort comic common company
concert conduct confirm congress connect consider control convince cook cool
copper copy coral core corn correct cost cotton couch country couple course
cousin cover coyote crack cradle craft cram crane crash crater crawl crazy
cream credit creek crew cricket crime crisp critic crop cross crouch crowd
crucial cruel cruise crumble crunch crush cry crystal cube culture cup cupboard
curious current curtain curve cushion custom cute cycle dad damage damp dance
danger daring dash daughter dawn day deal debate debris decade december decide
decline decorate decrease deer defense define defy degree delay deliver demand
demise denial dentist deny depart depend deposit depth deputy derive describe
desert design desk despair destroy detail detect develop device devote diagram
dial diamond diary dice diesel diet differ digital dignity dilemma dinner
dinosaur direct dirt disagree discover disease dish dismiss disorder display
distance divert divide divorce dizzy doctor document dog doll dolphin domain
donate donkey donor door dose double dove draft dragon drama drastic draw dream
dress drift drill drink drip drive drop drum dry duck dumb dune during dust
dutch duty dwarf dynamic eager eagle early earn earth easily east easy echo
ecology economy edge edit educate effort egg eight either elbow elder electric
elegant element elephant elevator elite else embark embody embrace emerge
emotion employ empower empty enable enact end endless endorse enemy energy
enforce engage engine enhance enjoy enlist enough enrich enroll ensure enter
entire entry envelope episode equal equip era erase erode erosion error erupt
escape essay essence estate eternal ethics evidence evil evoke evolve exact
example excess exchange excite exclude excuse execute exercise exhaust exhibit
exile exist exit exotic expand expect expire explain expose express extend
extra eye eyebrow fabric face faculty fade faint faith fall false fame family
famous fan fancy fantasy farm fashion fat fatal father fatigue fault favorite
feature february federal fee feed feel female fence festival fetch fever few
fiber fiction field figure file film filter final find fine finger finish fire
firm first fiscal fish fit fitness fix flag flame flash flat flavor flee flight
flip float flock floor flower fluid flush fly foam focus fog foil fold follow
food foot force forest forget fork fortune forum forward fossil foster found
fox fragile frame frequent fresh friend fringe frog front frost frown frozen
fruit fuel fun funny furnace fury future gadget gain galaxy gallery game gap
garage garbage garden garlic garment gas gasp gate gather gauge gaze general
genius genre gentle genuine gesture ghost giant gift giggle ginger giraffe girl
give glad glance glare glass glide glimpse globe gloom glory glove glow glue
goat goddess gold good goose gorilla gospel gossip govern gown grab grace grain
grant grape grass gravity great green grid grief grit grocery group grow grunt
guard guess guide guilt guitar gun gym habit hair half hammer hamster hand
happy harbor hard harsh harvest hat have hawk hazard head health heart heavy
hedgehog height hello helmet help hen hero hidden high hill hint hip hire
history hobby hockey hold hole holiday hollow home honey hood hope horn horror
horse hospital host hotel hour hover hub huge human humble humor hundred hungry
hunt hurdle hurry hurt husband hybrid ice icon idea identify idle ignore ill
illegal illness image imitate immense immune impact impose improve impulse inch
include income increase index indicate indoor industry infant inflict inform
inhale inherit initial inject injury inmate inner innocent input inquiry insane
insect inside inspire install intact interest into invest invite involve iron
island isolate issue item ivory jacket jaguar jar jazz jealous jeans jelly
jewel job join joke journey joy judge juice jump jungle junior junk just
kangaroo keen keep ketchup key kick kid kidney kind kingdom kiss kit kitchen
kite kitten kiwi knee knife knock know lab label labor ladder lady lake lamp
language laptop large later latin laugh laundry lava law lawn lawsuit layer
lazy leader leaf learn leave lecture left leg legal legend leisure lemon lend
length lens leopard lesson letter level liar liberty library license life lift
light like limb limit link lion liquid list little live lizard load loan
lobster local lock logic lonely long loop lottery loud lounge love loyal lucky
luggage lumber lunar lunch luxury lyrics machine mad magic magnet maid mail
main major make mammal man manage mandate mango mansion manual maple marble
march margin marine market marriage mask mass master match material math matrix
matter maximum maze meadow mean measure meat mechanic medal media melody melt
member memory mention menu mercy merge merit merry mesh message metal method
middle midnight milk million mimic mind minimum minor minute miracle mirror
misery miss mistake mix mixed mixture mobile model modify mom moment monitor
monkey monster month moon moral more morning mosquito mother motion motor
mountain mouse move movie much muffin mule multiply muscle museum mushroom
music must mutual myself mystery myth naive name napkin narrow nasty nation
nature near neck need negative neglect neither nephew nerve nest net network
neutral never news next nice night noble noise nominee noodle normal north nose
notable note nothing notice novel now nuclear number nurse nut oak obey object
oblige obscure observe obtain obvious occur ocean october odor off offer office
often oil okay old olive olympic omit once one onion online only open opera
opinion oppose option orange orbit orchard order ordinary organ orient original
orphan ostrich other outdoor outer output outside oval oven over own owner
oxygen oyster ozone pact paddle page pair palace palm panda panel panic panther
paper parade parent park parrot party pass patch path patient patrol pattern
pause pave payment peace peanut pear peasant pelican pen penalty pencil people
pepper perfect permit person pet phone photo phrase physical piano picnic
picture piece pig pigeon pill pilot pink pioneer pipe pistol pitch pizza place
planet plastic plate play please pledge pluck plug plunge poem poet point polar
pole police pond pony pool popular portion position possible post potato
pottery poverty powder power practice praise predict prefer prepare present
pretty prevent price pride primary print priority prison private prize problem
process produce profit program project promote proof property prosper protect
proud provide public pudding pull pulp pulse pumpkin punch pupil puppy purchase
purity purpose purse push put puzzle pyramid quality quantum quarter question
quick quit quiz quote rabbit raccoon race rack radar radio rail rain raise
rally ramp ranch random range rapid rare rate rather raven raw razor ready real
reason rebel rebuild recall receive recipe record recycle reduce reflect reform
refuse region regret regular reject relax release relief rely remain remember
remind remove render renew rent reopen repair repeat replace report require
rescue resemble resist resource response result retire retreat return reunion
reveal review reward rhythm rib ribbon rice rich ride ridge rifle right rigid
ring riot ripple risk ritual rival river road roast robot robust rocket romance
roof rookie room rose rotate rough round route royal rubber rude rug rule run
runway rural sad saddle sadness safe sail salad salmon salon salt salute same
sample sand satisfy satoshi sauce sausage save say scale scan scare scatter
scene scheme school science scissors scorpion scout scrap screen script scrub
sea search season seat second secret section security seed seek segment select
sell seminar senior sense sentence series service session settle setup seven
shadow shaft shallow share shed shell sheriff shield shift shine ship shiver
shock shoe shoot shop short shoulder shove shrimp shrug shuffle shy sibling
sick side siege sight sign silent silk silly silver similar simple since sing
siren sister situate six size skate sketch ski skill skin skirt skull slab slam
sleep slender slice slide slight slim slogan slot slow slush small smart smile
smoke smooth snack snake snap sniff snow soap soccer social sock soda soft
solar soldier solid solution solve someone song soon sorry sort soul sound soup
source south space spare spatial spawn speak special speed spell spend sphere
spice spider spike spin spirit split spoil sponsor spoon sport spot spray
spread spring spy square squeeze squirrel stable stadium staff stage stairs
stamp stand start state stay steak steel stem step stereo stick still sting
stock stomach stone stool story stove strategy street strike strong struggle
student stuff stumble style subject submit subway success such sudden suffer
sugar suggest suit summer sun sunny sunset super supply supreme sure surface
surge surprise surround survey suspect sustain swallow swamp swap swarm swear
sweet swift swim swing switch sword symbol symptom syrup system table tackle
tag tail talent talk tank tape target task taste tattoo taxi teach team tell
ten tenant tennis tent term test text thank that theme then theory there they
thing this thought three thrive throw thumb thunder ticket tide tiger tilt
timber time tiny tip tired tissue title toast tobacco today toddler toe
together toilet token tomato tomorrow tone tongue tonight tool tooth top topic
topple torch tornado tortoise toss total tourist toward tower town toy track
trade traffic tragic train transfer trap trash travel tray treat tree trend
trial tribe trick trigger trim trip trophy trouble truck true truly trumpet
trust truth try tube tuition tumble tuna tunnel turkey turn turtle twelve
twenty twice twin twist two type typical ugly umbrella unable unaware uncle
uncover under undo unfair unfold unhappy uniform unique unit universe unknown
unlock until unusual unveil update upgrade uphold upon upper upset urban urge
usage use used useful useless usual utility vacant vacuum vague valid valley
valve van vanish vapor various vast vault vehicle velvet vendor venture venue
verb verify version very vessel veteran viable vibrant vicious victory video
view village vintage violin virtual virus visa visit visual vital vivid vocal
voice void volcano volume vote voyage wage wagon wait walk wall walnut want
warfare warm warrior wash wasp waste water wave way wealth weapon wear weasel
weather web wedding weekend weird welcome west wet whale what wheat wheel when
where whip whisper wide width wife wild will win window wine wing wink winner
winter wire wisdom wise wish witness wolf woman wonder wood wool word work
world worry worth wrap wreck wrestle wrist write wrong yard year yellow you
young youth zebra zero zone zoo
"""

# The other lists, in NFC here so that they read well (and survive an editor that recomposes accents); they're
# used in NFKD, as BIP39 specifies, which is how the published files have them.
_CZECH = """
abdikace abeceda adresa agrese akce aktovka alej alkohol amputace ananas
andulka anekdota anketa antika anulovat archa arogance asfalt asistent aspirace
astma astronom atlas atletika atol autobus azyl babka bachor bacil baculka
badatel bageta bagr bahno bakterie balada baletka balkon balonek balvan balza
bambus bankomat barbar baret barman baroko barva baterka batoh bavlna bazalka
bazilika bazuka bedna beran beseda bestie beton bezinka bezmoc beztak bicykl
bidlo biftek bikiny bilance biograf biolog bitva bizon blahobyt blatouch blecha
bledule blesk blikat blizna blokovat bloudit blud bobek bobr bodlina bodnout
bohatost bojkot bojovat bokorys bolest borec borovice bota boubel bouchat bouda
boule bourat boxer bradavka brambora branka bratr brepta briketa brko brloh
bronz broskev brunetka brusinka brzda brzy bublina bubnovat buchta buditel
budka budova bufet bujarost bukvice buldok bulva bunda bunkr burza butik buvol
buzola bydlet bylina bytovka bzukot capart carevna cedr cedule cejch cejn cela
celer celkem celnice cenina cennost cenovka centrum cenzor cestopis cetka
chalupa chapadlo charita chata chechtat chemie chichot chirurg chlad chleba
chlubit chmel chmura chobot chochol chodba cholera chomout chopit choroba chov
chrapot chrlit chrt chrup chtivost chudina chutnat chvat chvilka chvost chyba
chystat chytit cibule cigareta cihelna cihla cinkot cirkus cisterna citace
citrus cizinec cizost clona cokoliv couvat ctitel ctnost cudnost cuketa cukr
cupot cvaknout cval cvik cvrkot cyklista daleko dareba datel datum dcera debata
dechovka decibel deficit deflace dekl dekret demokrat deprese derby deska
detektiv dikobraz diktovat dioda diplom disk displej divadlo divoch dlaha
dlouho dluhopis dnes dobro dobytek docent dochutit dodnes dohled dohoda dohra
dojem dojnice doklad dokola doktor dokument dolar doleva dolina doma dominant
domluvit domov donutit dopad dopis doplnit doposud doprovod dopustit dorazit
dorost dort dosah doslov dostatek dosud dosyta dotaz dotek dotknout doufat
doutnat dovozce dozadu doznat dozorce drahota drak dramatik dravec draze drdol
drobnost drogerie drozd drsnost drtit drzost duben duchovno dudek duha duhovka
dusit dusno dutost dvojice dvorec dynamit ekolog ekonomie elektron elipsa email
emise emoce empatie epizoda epocha epopej epos esej esence eskorta eskymo
etiketa euforie evoluce exekuce exkurze expedice exploze export extrakt facka
fajfka fakulta fanatik fantazie farmacie favorit fazole federace fejeton fenka
fialka figurant filozof filtr finance finta fixace fjord flanel flirt flotila
fond fosfor fotbal fotka foton frakce freska fronta fukar funkce fyzika galeje
garant genetika geolog gilotina glazura glejt golem golfista gotika graf
gramofon granule grep gril grog groteska guma hadice hadr hala halenka hanba
hanopis harfa harpuna havran hebkost hejkal hejno hejtman hektar helma hematom
herec herna heslo hezky historik hladovka hlasivky hlava hledat hlen hlodavec
hloh hloupost hltat hlubina hluchota hmat hmota hmyz hnis hnojivo hnout hoblina
hoboj hoch hodiny hodlat hodnota hodovat hojnost hokej holinka holka holub
homole honitba honorace horal horda horizont horko horlivec hormon hornina
horoskop horstvo hospoda hostina hotovost houba houf houpat houska hovor hradba
hranice hravost hrazda hrbolek hrdina hrdlo hrdost hrnek hrobka hromada hrot
hrouda hrozen hrstka hrubost hryzat hubenost hubnout hudba hukot humr husita
hustota hvozd hybnost hydrant hygiena hymna hysterik idylka ihned ikona iluze
imunita infekce inflace inkaso inovace inspekce internet invalida investor
inzerce ironie jablko jachta jahoda jakmile jakost jalovec jantar jarmark jaro
jasan jasno jatka javor jazyk jedinec jedle jednatel jehlan jekot jelen jelito
jemnost jenom jepice jeseter jevit jezdec jezero jinak jindy jinoch jiskra
jistota jitrnice jizva jmenovat jogurt jurta kabaret kabel kabinet kachna kadet
kadidlo kahan kajak kajuta kakao kaktus kalamita kalhoty kalibr kalnost kamera
kamkoliv kamna kanibal kanoe kantor kapalina kapela kapitola kapka kaple kapota
kapr kapusta kapybara karamel karotka karton kasa katalog katedra kauce kauza
kavalec kazajka kazeta kazivost kdekoliv kdesi kedluben kemp keramika kino
klacek kladivo klam klapot klasika klaun klec klenba klepat klesnout klid klima
klisna klobouk klokan klopa kloub klubovna klusat kluzkost kmen kmitat kmotr
kniha knot koalice koberec kobka kobliha kobyla kocour kohout kojenec kokos
koktejl kolaps koleda kolize kolo komando kometa komik komnata komora kompas
komunita konat koncept kondice konec konfese kongres konina konkurs kontakt
konzerva kopanec kopie kopnout koprovka korbel korektor kormidlo koroptev
korpus koruna koryto korzet kosatec kostka kotel kotleta kotoul koukat koupelna
kousek kouzlo kovboj koza kozoroh krabice krach krajina kralovat krasopis
kravata kredit krejcar kresba kreveta kriket kritik krize krkavec krmelec
krmivo krocan krok kronika kropit kroupa krovka krtek kruhadlo krupice krutost
krvinka krychle krypta krystal kryt kudlanka kufr kujnost kukla kulajda kulich
kulka kulomet kultura kuna kupodivu kurt kurzor kutil kvalita kvasinka kvestor
kynolog kyselina kytara kytice kytka kytovec kyvadlo labrador lachtan ladnost
laik lakomec lamela lampa lanovka lasice laso lastura latinka lavina lebka
leckdy leden lednice ledovka ledvina legenda legie legrace lehce lehkost
lehnout lektvar lenochod lentilka lepenka lepidlo letadlo letec letmo letokruh
levhart levitace levobok libra lichotka lidojed lidskost lihovina lijavec lilek
limetka linie linka linoleum listopad litina litovat lobista lodivod logika
logoped lokalita loket lomcovat lopata lopuch lord losos lotr loudal louh louka
louskat lovec lstivost lucerna lucifer lump lusk lustrace lvice lyra lyrika
lysina madam madlo magistr mahagon majetek majitel majorita makak makovice
makrela malba malina malovat malvice maminka mandle manko marnost masakr maskot
masopust matice matrika maturita mazanec mazivo mazlit mazurka mdloba mechanik
meditace medovina melasa meloun mentolka metla metoda metr mezera migrace
mihnout mihule mikina mikrofon milenec milimetr milost mimika mincovna minibar
minomet minulost miska mistr mixovat mladost mlha mlhovina mlok mlsat mluvit
mnich mnohem mobil mocnost modelka modlitba mohyla mokro molekula momentka
monarcha monokl monstrum montovat monzun mosaz moskyt most motivace motorka
motyka moucha moudrost mozaika mozek mozol mramor mravenec mrkev mrtvola mrzet
mrzutost mstitel mudrc muflon mulat mumie munice muset mutace muzeum muzikant
myslivec mzda nabourat nachytat nadace nadbytek nadhoz nadobro nadpis nahlas
nahnat nahodile nahradit naivita najednou najisto najmout naklonit nakonec
nakrmit nalevo namazat namluvit nanometr naoko naopak naostro napadat napevno
naplnit napnout naposled naprosto narodit naruby narychlo nasadit nasekat
naslepo nastat natolik navenek navrch navzdory nazvat nebe nechat necky
nedaleko nedbat neduh negace nehet nehoda nejen nejprve neklid nelibost
nemilost nemoc neochota neonka nepokoj nerost nerv nesmysl nesoulad netvor
neuron nevina nezvykle nicota nijak nikam nikdy nikl nikterak nitro nocleh
nohavice nominace nora norek nositel nosnost nouze noviny novota nozdra nuda
nudle nuget nutit nutnost nutrie nymfa obal obarvit obava obdiv obec obehnat
obejmout obezita obhajoba obilnice objasnit objekt obklopit oblast oblek obliba
obloha obluda obnos obohatit obojek obout obrazec obrna obruba obrys obsah
obsluha obstarat obuv obvaz obvinit obvod obvykle obyvatel obzor ocas ocel
ocenit ochladit ochota ochrana ocitnout odboj odbyt odchod odcizit odebrat
odeslat odevzdat odezva odhadce odhodit odjet odjinud odkaz odkoupit odliv
odluka odmlka odolnost odpad odpis odplout odpor odpustit odpykat odrazka
odsoudit odstup odsun odtok odtud odvaha odveta odvolat odvracet odznak ofina
ofsajd ohlas ohnisko ohrada ohrozit ohryzek okap okenice oklika okno okouzlit
okovy okrasa okres okrsek okruh okupant okurka okusit olejnina olizovat omak
omeleta omezit omladina omlouvat omluva omyl onehdy opakovat opasek operace
opice opilost opisovat opora opozice opravdu oproti orbital orchestr orgie
orlice orloj ortel osada oschnout osika osivo oslava oslepit oslnit oslovit
osnova osoba osolit ospalec osten ostraha ostuda ostych osvojit oteplit otisk
otop otrhat otrlost otrok otruby otvor ovanout ovar oves ovlivnit ovoce oxid
ozdoba pachatel pacient padouch pahorek pakt palanda palec palivo paluba
pamflet pamlsek panenka panika panna panovat panstvo pantofle paprika parketa
parodie parta paruka paryba paseka pasivita pastelka patent patrona pavouk
pazneht pazourek pecka pedagog pejsek peklo peloton penalta pendrek penze
periskop pero pestrost petarda petice petrolej pevnina pexeso pianista piha
pijavice pikle piknik pilina pilnost pilulka pinzeta pipeta pisatel pistole
pitevna pivnice pivovar placenta plakat plamen planeta plastika platit plavidlo
plaz plech plemeno plenta ples pletivo plevel plivat plnit plno plocha plodina
plomba plout pluk plyn pobavit pobyt pochod pocit poctivec podat podcenit
podepsat podhled podivit podklad podmanit podnik podoba podpora podraz podstata
podvod podzim poezie pohanka pohnutka pohovor pohroma pohyb pointa pojistka
pojmout pokazit pokles pokoj pokrok pokuta pokyn poledne polibek polknout
poloha polynom pomalu pominout pomlka pomoc pomsta pomyslet ponechat ponorka
ponurost popadat popel popisek poplach poprosit popsat popud poradce porce
porod porucha poryv posadit posed posila poskok poslanec posoudit pospolu
postava posudek posyp potah potkan potlesk potomek potrava potupa potvora
poukaz pouto pouzdro povaha povidla povlak povoz povrch povstat povyk povzdech
pozdrav pozemek poznatek pozor pozvat pracovat prahory praktika prales praotec
praporek prase pravda princip prkno probudit procento prodej profese prohra
projekt prolomit promile pronikat propad prorok prosba proton proutek provaz
prskavka prsten prudkost prut prvek prvohory psanec psovod pstruh ptactvo
puberta puch pudl pukavec puklina pukrle pult pumpa punc pupen pusa pusinka
pustina putovat putyka pyramida pysk pytel racek rachot radiace radnice radon
raft ragby raketa rakovina rameno rampouch rande rarach rarita rasovna rastr
ratolest razance razidlo reagovat reakce recept redaktor referent reflex rejnok
reklama rekord rekrut rektor reputace revize revma revolver rezerva riskovat
riziko robotika rodokmen rohovka rokle rokoko romaneto ropovod ropucha rorejs
rosol rostlina rotmistr rotoped rotunda roubenka roucho roup roura rovina
rovnice rozbor rozchod rozdat rozeznat rozhodce rozinka rozjezd rozkaz rozloha
rozmar rozpad rozruch rozsah roztok rozum rozvod rubrika ruchadlo rukavice
rukopis ryba rybolov rychlost rydlo rypadlo rytina ryzost sadista sahat sako
samec samizdat samota sanitka sardinka sasanka satelit sazba sazenice sbor
schovat sebranka secese sedadlo sediment sedlo sehnat sejmout sekera sekta
sekunda sekvoje semeno seno servis sesadit seshora seskok seslat sestra sesuv
sesypat setba setina setkat setnout setrvat sever seznam shoda shrnout sifon
silnice sirka sirotek sirup situace skafandr skalisko skanzen skaut skeptik
skica skladba sklenice sklo skluz skoba skokan skoro skripta skrz skupina
skvost skvrna slabika sladidlo slanina slast slavnost sledovat slepec sleva
slezina slib slina sliznice slon sloupek slovo sluch sluha slunce slupka slza
smaragd smetana smilstvo smlouva smog smrad smrk smrtka smutek smysl snad snaha
snob sobota socha sodovka sokol sopka sotva souboj soucit soudce souhlas soulad
soumrak souprava soused soutok souviset spalovna spasitel spis splav spodek
spojenec spolu sponzor spornost spousta sprcha spustit sranda sraz srdce srna
srnec srovnat srpen srst srub stanice starosta statika stavba stehno stezka
stodola stolek stopa storno stoupat strach stres strhnout strom struna studna
stupnice stvol styk subjekt subtropy suchar sudost sukno sundat sunout surikata
surovina svah svalstvo svetr svatba svazek svisle svitek svoboda svodidlo
svorka svrab sykavka sykot synek synovec sypat sypkost syrovost sysel sytost
tabletka tabule tahoun tajemno tajfun tajga tajit tajnost taktika tamhle tampon
tancovat tanec tanker tapeta tavenina tazatel technika tehdy tekutina telefon
temnota tendence tenista tenor teplota tepna teprve terapie termoska textil
ticho tiskopis titulek tkadlec tkanina tlapka tleskat tlukot tlupa tmel toaleta
topinka topol torzo touha toulec tradice traktor tramp trasa traverza trefit
trest trezor trhavina trhlina trochu trojice troska trouba trpce trpitel
trpkost trubec truchlit truhlice trus trvat tudy tuhnout tuhost tundra turista
turnaj tuzemsko tvaroh tvorba tvrdost tvrz tygr tykev ubohost uboze ubrat
ubrousek ubrus ubytovna ucho uctivost udivit uhradit ujednat ujistit ujmout
ukazatel uklidnit uklonit ukotvit ukrojit ulice ulita ulovit umyvadlo unavit
uniforma uniknout upadnout uplatnit uplynout upoutat upravit uran urazit
usednout usilovat usmrtit usnadnit usnout usoudit ustlat ustrnout utahovat
utkat utlumit utonout utopenec utrousit uvalit uvolnit uvozovka uzdravit uzel
uzenina uzlina uznat vagon valcha valoun vana vandal vanilka varan varhany
varovat vcelku vchod vdova vedro vegetace vejce velbloud veletrh velitel velmoc
velryba venkov veranda verze veselka veskrze vesnice vespodu vesta veterina
veverka vibrace vichr videohra vidina vidle vila vinice viset vitalita vize
vizitka vjezd vklad vkus vlajka vlak vlasec vlevo vlhkost vliv vlnovka vloupat
vnucovat vnuk voda vodivost vodoznak vodstvo vojensky vojna vojsko volant volba
volit volno voskovka vozidlo vozovna vpravo vrabec vracet vrah vrata vrba
vrcholek vrhat vrstva vrtule vsadit vstoupit vstup vtip vybavit vybrat vychovat
vydat vydra vyfotit vyhledat vyhnout vyhodit vyhradit vyhubit vyjasnit vyjet
vyjmout vyklopit vykonat vylekat vymazat vymezit vymizet vymyslet vynechat
vynikat vynutit vypadat vyplatit vypravit vypustit vyrazit vyrovnat vyrvat
vyslovit vysoko vystavit vysunout vysypat vytasit vytesat vytratit vyvinout
vyvolat vyvrhel vyzdobit vyznat vzadu vzbudit vzchopit vzdor vzduch vzdychat
vzestup vzhledem vzkaz vzlykat vznik vzorek vzpoura vztah vztek xylofon zabrat
zabydlet zachovat zadarmo zadusit zafoukat zahltit zahodit zahrada zahynout
zajatec zajet zajistit zaklepat zakoupit zalepit zamezit zamotat zamyslet
zanechat zanikat zaplatit zapojit zapsat zarazit zastavit zasunout zatajit
zatemnit zatknout zaujmout zavalit zavelet zavinit zavolat zavrtat zazvonit
zbavit zbrusu zbudovat zbytek zdaleka zdarma zdatnost zdivo zdobit zdroj zdvih
zdymadlo zelenina zeman zemina zeptat zezadu zezdola zhatit zhltnout zhluboka
zhotovit zhruba zima zimnice zjemnit zklamat zkoumat zkratka zkumavka zlato
zlehka zloba zlom zlost zlozvyk zmapovat zmar zmatek zmije zmizet zmocnit
zmodrat zmrzlina zmutovat znak znalost znamenat znovu zobrazit zotavit zoubek
zoufale zplodit zpomalit zprava zprostit zprudka zprvu zrada zranit zrcadlo
zrnitost zrno zrovna zrychlit zrzavost zticha ztratit zubovina zubr zvednout
zvenku zvesela zvon zvrat zvukovod zvyk
"""

_FRENCH = """
abaisser abandon abdiquer abeille abolir aborder aboutir aboyer abrasif
abreuver abriter abroger abrupt absence absolu absurde abusif abyssal académie
acajou acarien accabler accepter acclamer accolade accroche accuser acerbe
achat acheter aciduler acier acompte acquérir acronyme acteur actif actuel
adepte adéquat adhésif adjectif adjuger admettre admirer adopter adorer adoucir
adresse adroit adulte adverbe aérer aéronef affaire affecter affiche affreux
affubler agacer agencer agile agiter agrafer agréable agrume aider aiguille
ailier aimable aisance ajouter ajuster alarmer alchimie alerte algèbre algue
aliéner aliment alléger alliage allouer allumer alourdir alpaga altesse alvéole
amateur ambigu ambre aménager amertume amidon amiral amorcer amour amovible
amphibie ampleur amusant analyse anaphore anarchie anatomie ancien anéantir
angle angoisse anguleux animal annexer annonce annuel anodin anomalie anonyme
anormal antenne antidote anxieux apaiser apéritif aplanir apologie appareil
appeler apporter appuyer aquarium aqueduc arbitre arbuste ardeur ardoise argent
arlequin armature armement armoire armure arpenter arracher arriver arroser
arsenic artériel article aspect asphalte aspirer assaut asservir assiette
associer assurer asticot astre astuce atelier atome atrium atroce attaque
attentif attirer attraper aubaine auberge audace audible augurer aurore automne
autruche avaler avancer avarice avenir averse aveugle aviateur avide avion
aviser avoine avouer avril axial axiome badge bafouer bagage baguette baignade
balancer balcon baleine balisage bambin bancaire bandage banlieue bannière
banquier barbier baril baron barque barrage bassin bastion bataille bateau
batterie baudrier bavarder belette bélier belote bénéfice berceau berger
berline bermuda besace besogne bétail beurre biberon bicycle bidule bijou bilan
bilingue billard binaire biologie biopsie biotype biscuit bison bistouri bitume
bizarre blafard blague blanchir blessant blinder blond bloquer blouson bobard
bobine boire boiser bolide bonbon bondir bonheur bonifier bonus bordure borne
botte boucle boueux bougie boulon bouquin bourse boussole boutique boxeur
branche brasier brave brebis brèche breuvage bricoler brigade brillant brioche
brique brochure broder bronzer brousse broyeur brume brusque brutal bruyant
buffle buisson bulletin bureau burin bustier butiner butoir buvable buvette
cabanon cabine cachette cadeau cadre caféine caillou caisson calculer calepin
calibre calmer calomnie calvaire camarade caméra camion campagne canal caneton
canon cantine canular capable caporal caprice capsule capter capuche carabine
carbone caresser caribou carnage carotte carreau carton cascade casier casque
cassure causer caution cavalier caverne caviar cédille ceinture céleste cellule
cendrier censurer central cercle cérébral cerise cerner cerveau cesser chagrin
chaise chaleur chambre chance chapitre charbon chasseur chaton chausson
chavirer chemise chenille chéquier chercher cheval chien chiffre chignon
chimère chiot chlorure chocolat choisir chose chouette chrome chute cigare
cigogne cimenter cinéma cintrer circuler cirer cirque citerne citoyen citron
civil clairon clameur claquer classe clavier client cligner climat clivage
cloche clonage cloporte cobalt cobra cocasse cocotier coder codifier coffre
cogner cohésion coiffer coincer colère colibri colline colmater colonel combat
comédie commande compact concert conduire confier congeler connoter consonne
contact convexe copain copie corail corbeau cordage corniche corpus correct
cortège cosmique costume coton coude coupure courage couteau couvrir coyote
crabe crainte cravate crayon créature créditer crémeux creuser crevette cribler
crier cristal critère croire croquer crotale crucial cruel crypter cubique
cueillir cuillère cuisine cuivre culminer cultiver cumuler cupide curatif
curseur cyanure cycle cylindre cynique daigner damier danger danseur dauphin
débattre débiter déborder débrider débutant décaler décembre déchirer décider
déclarer décorer décrire décupler dédale déductif déesse défensif défiler
défrayer dégager dégivrer déglutir dégrafer déjeuner délice déloger demander
demeurer démolir dénicher dénouer dentelle dénuder départ dépenser déphaser
déplacer déposer déranger dérober désastre descente désert désigner désobéir
dessiner destrier détacher détester détourer détresse devancer devenir deviner
devoir diable dialogue diamant dicter différer digérer digital digne diluer
dimanche diminuer dioxyde directif diriger discuter disposer dissiper distance
divertir diviser docile docteur dogme doigt domaine domicile dompter donateur
donjon donner dopamine dortoir dorure dosage doseur dossier dotation douanier
double douceur douter doyen dragon draper dresser dribbler droiture duperie
duplexe durable durcir dynastie éblouir écarter écharpe échelle éclairer
éclipse éclore écluse école économie écorce écouter écraser écrémer écrivain
écrou écume écureuil édifier éduquer effacer effectif effigie effort effrayer
effusion égaliser égarer éjecter élaborer élargir électron élégant éléphant
élève éligible élitisme éloge élucider éluder emballer embellir embryon
émeraude émission emmener émotion émouvoir empereur employer emporter emprise
émulsion encadrer enchère enclave encoche endiguer endosser endroit enduire
énergie enfance enfermer enfouir engager engin englober énigme enjamber enjeu
enlever ennemi ennuyeux enrichir enrobage enseigne entasser entendre entier
entourer entraver énumérer envahir enviable envoyer enzyme éolien épaissir
épargne épatant épaule épicerie épidémie épier épilogue épine épisode épitaphe
époque épreuve éprouver épuisant équerre équipe ériger érosion erreur éruption
escalier espadon espèce espiègle espoir esprit esquiver essayer essence essieu
essorer estime estomac estrade étagère étaler étanche étatique éteindre
étendoir éternel éthanol éthique ethnie étirer étoffer étoile étonnant étourdir
étrange étroit étude euphorie évaluer évasion éventail évidence éviter évolutif
évoquer exact exagérer exaucer exceller excitant exclusif excuse exécuter
exemple exercer exhaler exhorter exigence exiler exister exotique expédier
explorer exposer exprimer exquis extensif extraire exulter fable fabuleux
facette facile facture faiblir falaise fameux famille farceur farfelu farine
farouche fasciner fatal fatigue faucon fautif faveur favori fébrile féconder
fédérer félin femme fémur fendoir féodal fermer féroce ferveur festival feuille
feutre février fiasco ficeler fictif fidèle figure filature filetage filière
filleul filmer filou filtrer financer finir fiole firme fissure fixer flairer
flamme flasque flatteur fléau flèche fleur flexion flocon flore fluctuer fluide
fluvial folie fonderie fongible fontaine forcer forgeron formuler fortune
fossile foudre fougère fouiller foulure fourmi fragile fraise franchir frapper
frayeur frégate freiner frelon frémir frénésie frère friable friction frisson
frivole froid fromage frontal frotter fruit fugitif fuite fureur furieux furtif
fusion futur gagner galaxie galerie gambader garantir gardien garnir garrigue
gazelle gazon géant gélatine gélule gendarme général génie genou gentil
géologie géomètre géranium germe gestuel geyser gibier gicler girafe givre
glace glaive glisser globe gloire glorieux golfeur gomme gonfler gorge gorille
goudron gouffre goulot goupille gourmand goutte graduel graffiti graine grand
grappin gratuit gravir grenat griffure griller grimper grogner gronder grotte
groupe gruger grutier gruyère guépard guerrier guide guimauve guitare gustatif
gymnaste gyrostat habitude hachoir halte hameau hangar hanneton haricot
harmonie harpon hasard hélium hématome herbe hérisson hermine héron hésiter
heureux hiberner hibou hilarant histoire hiver homard hommage homogène honneur
honorer honteux horde horizon horloge hormone horrible houleux housse hublot
huileux humain humble humide humour hurler hydromel hygiène hymne hypnose
idylle ignorer iguane illicite illusion image imbiber imiter immense immobile
immuable impact impérial implorer imposer imprimer imputer incarner incendie
incident incliner incolore indexer indice inductif inédit ineptie inexact
infini infliger informer infusion ingérer inhaler inhiber injecter injure
innocent inoculer inonder inscrire insecte insigne insolite inspirer instinct
insulter intact intense intime intrigue intuitif inutile invasion inventer
inviter invoquer ironique irradier irréel irriter isoler ivoire ivresse jaguar
jaillir jambe janvier jardin jauger jaune javelot jetable jeton jeudi jeunesse
joindre joncher jongler joueur jouissif journal jovial joyau joyeux jubiler
jugement junior jupon juriste justice juteux juvénile kayak kimono kiosque
label labial labourer lacérer lactose lagune laine laisser laitier lambeau
lamelle lampe lanceur langage lanterne lapin largeur larme laurier lavabo
lavoir lecture légal léger légume lessive lettre levier lexique lézard liasse
libérer libre licence licorne liège lièvre ligature ligoter ligue limer limite
limonade limpide linéaire lingot lionceau liquide lisière lister lithium litige
littoral livreur logique lointain loisir lombric loterie louer lourd loutre
louve loyal lubie lucide lucratif lueur lugubre luisant lumière lunaire lundi
luron lutter luxueux machine magasin magenta magique maigre maillon maintien
mairie maison majorer malaxer maléfice malheur malice mallette mammouth
mandater maniable manquant manteau manuel marathon marbre marchand mardi
maritime marqueur marron marteler mascotte massif matériel matière matraque
maudire maussade mauve maximal méchant méconnu médaille médecin méditer méduse
meilleur mélange mélodie membre mémoire menacer mener menhir mensonge mentor
mercredi mérite merle messager mesure métal météore méthode métier meuble
miauler microbe miette mignon migrer milieu million mimique mince minéral
minimal minorer minute miracle miroiter missile mixte mobile moderne moelleux
mondial moniteur monnaie monotone monstre montagne monument moqueur morceau
morsure mortier moteur motif mouche moufle moulin mousson mouton mouvant
multiple munition muraille murène murmure muscle muséum musicien mutation muter
mutuel myriade myrtille mystère mythique nageur nappe narquois narrer natation
nation nature naufrage nautique navire nébuleux nectar néfaste négation
négliger négocier neige nerveux nettoyer neurone neutron neveu niche nickel
nitrate niveau noble nocif nocturne noirceur noisette nomade nombreux nommer
normatif notable notifier notoire nourrir nouveau novateur novembre novice
nuage nuancer nuire nuisible numéro nuptial nuque nutritif obéir objectif
obliger obscur observer obstacle obtenir obturer occasion occuper océan octobre
octroyer octupler oculaire odeur odorant offenser officier offrir ogive oiseau
oisillon olfactif olivier ombrage omettre onctueux onduler onéreux onirique
opale opaque opérer opinion opportun opprimer opter optique orageux orange
orbite ordonner oreille organe orgueil orifice ornement orque ortie osciller
osmose ossature otarie ouragan ourson outil outrager ouvrage ovation oxyde
oxygène ozone paisible palace palmarès palourde palper panache panda pangolin
paniquer panneau panorama pantalon papaye papier papoter papyrus paradoxe
parcelle paresse parfumer parler parole parrain parsemer partager parure
parvenir passion pastèque paternel patience patron pavillon pavoiser payer
paysage peigne peintre pelage pélican pelle pelouse peluche pendule pénétrer
pénible pensif pénurie pépite péplum perdrix perforer période permuter perplexe
persil perte peser pétale petit pétrir peuple pharaon phobie phoque photon
phrase physique piano pictural pièce pierre pieuvre pilote pinceau pipette
piquer pirogue piscine piston pivoter pixel pizza placard plafond plaisir
planer plaque plastron plateau pleurer plexus pliage plomb plonger pluie
plumage pochette poésie poète pointe poirier poisson poivre polaire policier
pollen polygone pommade pompier ponctuel pondérer poney portique position
posséder posture potager poteau potion pouce poulain poumon pourpre poussin
pouvoir prairie pratique précieux prédire préfixe prélude prénom présence
prétexte prévoir primitif prince prison priver problème procéder prodige
profond progrès proie projeter prologue promener propre prospère protéger
prouesse proverbe prudence pruneau psychose public puceron puiser pulpe pulsar
punaise punitif pupitre purifier puzzle pyramide quasar querelle question
quiétude quitter quotient racine raconter radieux ragondin raideur raisin
ralentir rallonge ramasser rapide rasage ratisser ravager ravin rayonner
réactif réagir réaliser réanimer recevoir réciter réclamer récolter recruter
reculer recycler rédiger redouter refaire réflexe réformer refrain refuge
régalien région réglage régulier réitérer rejeter rejouer relatif relever
relief remarque remède remise remonter remplir remuer renard renfort renifler
renoncer rentrer renvoi replier reporter reprise reptile requin réserve
résineux résoudre respect rester résultat rétablir retenir réticule retomber
retracer réunion réussir revanche revivre révolte révulsif richesse rideau
rieur rigide rigoler rincer riposter risible risque rituel rival rivière
rocheux romance rompre ronce rondin roseau rosier rotatif rotor rotule rouge
rouille rouleau routine royaume ruban rubis ruche ruelle rugueux ruiner
ruisseau ruser rustique rythme sabler saboter sabre sacoche safari sagesse
saisir salade salive salon saluer samedi sanction sanglier sarcasme sardine
saturer saugrenu saumon sauter sauvage savant savonner scalpel scandale
scélérat scénario sceptre schéma science scinder score scrutin sculpter séance
sécable sécher secouer sécréter sédatif séduire seigneur séjour sélectif
semaine sembler semence séminal sénateur sensible sentence séparer séquence
serein sergent sérieux serrure sérum service sésame sévir sevrage sextuple
sidéral siècle siéger siffler sigle signal silence silicium simple sincère
sinistre siphon sirop sismique situer skier social socle sodium soigneux soldat
soleil solitude soluble sombre sommeil somnoler sonde songeur sonnette sonore
sorcier sortir sosie sottise soucieux soudure souffle soulever soupape source
soutirer souvenir spacieux spatial spécial sphère spiral stable station sternum
stimulus stipuler strict studieux stupeur styliste sublime substrat subtil
subvenir succès sucre suffixe suggérer suiveur sulfate superbe supplier surface
suricate surmener surprise sursaut survie suspect syllabe symbole symétrie
synapse syntaxe système tabac tablier tactile tailler talent talisman talonner
tambour tamiser tangible tapis taquiner tarder tarif tartine tasse tatami
tatouage taupe taureau taxer témoin temporel tenaille tendre teneur tenir
tension terminer terne terrible tétine texte thème théorie thérapie thorax
tibia tiède timide tirelire tiroir tissu titane titre tituber toboggan tolérant
tomate tonique tonneau toponyme torche tordre tornade torpille torrent torse
tortue totem toucher tournage tousser toxine traction trafic tragique trahir
train trancher travail trèfle tremper trésor treuil triage tribunal tricoter
trilogie triomphe tripler triturer trivial trombone tronc tropical troupeau
tuile tulipe tumulte tunnel turbine tuteur tutoyer tuyau tympan typhon typique
tyran ubuesque ultime ultrason unanime unifier union unique unitaire univers
uranium urbain urticant usage usine usuel usure utile utopie vacarme vaccin
vagabond vague vaillant vaincre vaisseau valable valise vallon valve vampire
vanille vapeur varier vaseux vassal vaste vecteur vedette végétal véhicule
veinard véloce vendredi vénérer venger venimeux ventouse verdure vérin vernir
verrou verser vertu veston vétéran vétuste vexant vexer viaduc viande victoire
vidange vidéo vignette vigueur vilain village vinaigre violon vipère virement
virtuose virus visage viseur vision visqueux visuel vital vitesse viticole
vitrine vivace vivipare vocation voguer voile voisin voiture volaille volcan
voltiger volume vorace vortex voter vouloir voyage voyelle wagon xénon yacht
zèbre zénith zeste zoologie
"""

_ITALIAN = """
abaco abbaglio abbinato abete abisso abolire abrasivo abrogato accadere accenno
accusato acetone achille acido acqua acre acrilico acrobata acuto adagio
addebito addome adeguato aderire adipe adottare adulare affabile affetto
affisso affranto aforisma afoso africano agave agente agevole aggancio agire
agitare agonismo agricolo agrumeto aguzzo alabarda alato albatro alberato albo
albume alce alcolico alettone alfa algebra aliante alibi alimento allagato
allegro allievo allodola allusivo almeno alogeno alpaca alpestre altalena
alterno alticcio altrove alunno alveolo alzare amalgama amanita amarena ambito
ambrato ameba america ametista amico ammasso ammenda ammirare ammonito amore
ampio ampliare amuleto anacardo anagrafe analista anarchia anatra anca ancella
ancora andare andrea anello angelo angolare angusto anima annegare annidato
anno annuncio anonimo anticipo anzi apatico apertura apode apparire appetito
appoggio approdo appunto aprile arabica arachide aragosta araldica arancio
aratura arazzo arbitro archivio ardito arenile argento argine arguto aria
armonia arnese arredato arringa arrosto arsenico arso artefice arzillo asciutto
ascolto asepsi asettico asfalto asino asola aspirato aspro assaggio asse
assoluto assurdo asta astenuto astice astratto atavico ateismo atomico atono
attesa attivare attorno attrito attuale ausilio austria autista autonomo
autunno avanzato avere avvenire avviso avvolgere azione azoto azzimo azzurro
babele baccano bacino baco badessa badilata bagnato baita balcone baldo balena
ballata balzano bambino bandire baraonda barbaro barca baritono barlume barocco
basilico basso batosta battuto baule bava bavosa becco beffa belgio belva benda
benevole benigno benzina bere berlina beta bibita bici bidone bifido biga
bilancia bimbo binocolo biologo bipede bipolare birbante birra biscotto bisesto
bisnonno bisonte bisturi bizzarro blando blatta bollito bonifico bordo bosco
botanico bottino bozzolo braccio bradipo brama branca bravura bretella brevetto
brezza briglia brillante brindare broccolo brodo bronzina brullo bruno bubbone
buca budino buffone buio bulbo buono burlone burrasca bussola busta cadetto
caduco calamaro calcolo calesse calibro calmo caloria cambusa camerata camicia
cammino camola campale canapa candela cane canino canotto cantina capace
capello capitolo capogiro cappero capra capsula carapace carcassa cardo carisma
carovana carretto cartolina casaccio cascata caserma caso cassone castello
casuale catasta catena catrame cauto cavillo cedibile cedrata cefalo celebre
cellulare cena cenone centesimo ceramica cercare certo cerume cervello cesoia
cespo ceto chela chiaro chicca chiedere chimera china chirurgo chitarra ciao
ciclismo cifrare cigno cilindro ciottolo circa cirrosi citrico cittadino ciuffo
civetta civile classico clinica cloro cocco codardo codice coerente cognome
collare colmato colore colposo coltivato colza coma cometa commando comodo
computer comune conciso condurre conferma congelare coniuge connesso conoscere
consumo continuo convegno coperto copione coppia copricapo corazza cordata
coricato cornice corolla corpo corredo corsia cortese cosmico costante cottura
covato cratere cravatta creato credere cremoso crescita creta criceto crinale
crisi critico croce cronaca crostata cruciale crusca cucire cuculo cugino
cullato cupola curatore cursore curvo cuscino custode dado daino dalmata
damerino daniela dannoso danzare datato davanti davvero debutto decennio deciso
declino decollo decreto dedicato definito deforme degno delegare delfino
delirio delta demenza denotato dentro deposito derapata derivare deroga
descritto deserto desiderio desumere detersivo devoto diametro dicembre diedro
difeso diffuso digerire digitale diluvio dinamico dinnanzi dipinto diploma
dipolo diradare dire dirotto dirupo disagio discreto disfare disgelo disposto
distanza disumano dito divano divelto dividere divorato doblone docente
doganale dogma dolce domato domenica dominare dondolo dono dormire dote dottore
dovuto dozzina drago druido dubbio dubitare ducale duna duomo duplice duraturo
ebano eccesso ecco eclissi economia edera edicola edile editoria educare
egemonia egli egoismo egregio elaborato elargire elegante elencato eletto
elevare elfico elica elmo elsa eluso emanato emblema emesso emiro emotivo
emozione empirico emulo endemico enduro energia enfasi enoteca entrare enzima
epatite epilogo episodio epocale eppure equatore erario erba erboso erede
eremita erigere ermetico eroe erosivo errante esagono esame esanime esaudire
esca esempio esercito esibito esigente esistere esito esofago esortato esoso
espanso espresso essenza esso esteso estimare estonia estroso esultare etilico
etnico etrusco etto euclideo europa evaso evidenza evitato evoluto evviva
fabbrica faccenda fachiro falco famiglia fanale fanfara fango fantasma fare
farfalla farinoso farmaco fascia fastoso fasullo faticare fato favoloso febbre
fecola fede fegato felpa feltro femmina fendere fenomeno fermento ferro fertile
fessura festivo fetta feudo fiaba fiducia fifa figurato filo finanza finestra
finire fiore fiscale fisico fiume flacone flamenco flebo flemma florido fluente
fluoro fobico focaccia focoso foderato foglio folata folclore folgore fondente
fonetico fonia fontana forbito forchetta foresta formica fornaio foro fortezza
forzare fosfato fosso fracasso frana frassino fratello freccetta frenata fresco
frigo frollino fronde frugale frutta fucilata fucsia fuggente fulmine fulvo
fumante fumetto fumoso fune funzione fuoco furbo furgone furore fuso futile
gabbiano gaffe galateo gallina galoppo gambero gamma garanzia garbo garofano
garzone gasdotto gasolio gastrico gatto gaudio gazebo gazzella geco gelatina
gelso gemello gemmato gene genitore gennaio genotipo gergo ghepardo ghiaccio
ghisa giallo gilda ginepro giocare gioiello giorno giove girato girone gittata
giudizio giurato giusto globulo glutine gnomo gobba golf gomito gommone gonfio
gonna governo gracile grado grafico grammo grande grattare gravoso grazia greca
gregge grifone grigio grinza grotta gruppo guadagno guaio guanto guardare gufo
guidare ibernato icona identico idillio idolo idra idrico idrogeno igiene
ignaro ignorato ilare illeso illogico illudere imballo imbevuto imbocco imbuto
immane immerso immolato impacco impeto impiego importo impronta inalare
inarcare inattivo incanto incendio inchino incisivo incluso incontro incrocio
incubo indagine india indole inedito infatti infilare inflitto ingaggio ingegno
inglese ingordo ingrosso innesco inodore inoltrare inondato insano insetto
insieme insonnia insulina intasato intero intonaco intuito inumidire invalido
invece invito iperbole ipnotico ipotesi ippica iride irlanda ironico irrigato
irrorare isolato isotopo isterico istituto istrice italia iterare labbro
labirinto lacca lacerato lacrima lacuna laddove lago lampo lancetta lanterna
lardoso larga laringe lastra latenza latino lattuga lavagna lavoro legale
leggero lembo lentezza lenza leone lepre lesivo lessato lesto letterale leva
levigato libero lido lievito lilla limatura limitare limpido lineare lingua
liquido lira lirica lisca lite litigio livrea locanda lode logica lombare
londra longevo loquace lorenzo loto lotteria luce lucidato lumaca luminoso
lungo lupo luppolo lusinga lusso lutto macabro macchina macero macinato madama
magico maglia magnete magro maiolica malafede malgrado malinteso malsano malto
malumore mana mancia mandorla mangiare manifesto mannaro manovra mansarda
mantide manubrio mappa maratona marcire maretta marmo marsupio maschera massaia
mastino materasso matricola mattone maturo mazurca meandro meccanico mecenate
medesimo meditare mega melassa melis melodia meninge meno mensola mercurio
merenda merlo meschino mese messere mestolo metallo metodo mettere miagolare
mica micelio michele microbo midollo miele migliore milano milite mimosa
minerale mini minore mirino mirtillo miscela missiva misto misurare mitezza
mitigare mitra mittente mnemonico modello modifica modulo mogano mogio mole
molosso monastero monco mondina monetario monile monotono monsone montato
monviso mora mordere morsicato mostro motivato motosega motto movenza movimento
mozzo mucca mucosa muffa mughetto mugnaio mulatto mulinello multiplo mummia
munto muovere murale musa muscolo musica mutevole muto nababbo nafta nanometro
narciso narice narrato nascere nastrare naturale nautica naviglio nebulosa
necrosi negativo negozio nemmeno neofita neretto nervo nessuno nettuno neutrale
neve nevrotico nicchia ninfa nitido nobile nocivo nodo nome nomina nordico
normale norvegese nostrano notare notizia notturno novella nucleo nulla numero
nuovo nutrire nuvola nuziale oasi obbedire obbligo obelisco oblio obolo
obsoleto occasione occhio occidente occorrere occultare ocra oculato odierno
odorare offerta offrire offuscato oggetto oggi ognuno olandese olfatto oliato
oliva ologramma oltre omaggio ombelico ombra omega omissione ondoso onere onice
onnivoro onorevole onta operato opinione opposto oracolo orafo ordine orecchino
orefice orfano organico origine orizzonte orma ormeggio ornativo orologio
orrendo orribile ortensia ortica orzata orzo osare oscurare osmosi ospedale
ospite ossa ossidare ostacolo oste otite otre ottagono ottimo ottobre ovale
ovest ovino oviparo ovocito ovunque ovviare ozio pacchetto pace pacifico
padella padrone paese paga pagina palazzina palesare pallido palo palude
pandoro pannello paolo paonazzo paprica parabola parcella parere pargolo pari
parlato parola partire parvenza parziale passivo pasticca patacca patologia
pattume pavone peccato pedalare pedonale peggio peloso penare pendice penisola
pennuto penombra pensare pentola pepe pepita perbene percorso perdonato
perforare pergamena periodo permesso perno perplesso persuaso pertugio pervaso
pesatore pesista peso pestifero petalo pettine petulante pezzo piacere pianta
piattino piccino picozza piega pietra piffero pigiama pigolio pigro pila
pilifero pillola pilota pimpante pineta pinna pinolo pioggia piombo piramide
piretico pirite pirolisi pitone pizzico placebo planare plasma platano plenario
pochezza poderoso podismo poesia poggiare polenta poligono pollice polmonite
polpetta polso poltrona polvere pomice pomodoro ponte popoloso porfido poroso
porpora porre portata posa positivo possesso postulato potassio potere pranzo
prassi pratica precluso predica prefisso pregiato prelievo premere prenotare
preparato presenza pretesto prevalso prima principe privato problema procura
produrre profumo progetto prolunga promessa pronome proposta proroga proteso
prova prudente prugna prurito psiche pubblico pudica pugilato pugno pulce
pulito pulsante puntare pupazzo pupilla puro quadro qualcosa quasi querela
quota raccolto raddoppio radicale radunato raffica ragazzo ragione ragno
ramarro ramingo ramo randagio rantolare rapato rapina rappreso rasatura
raschiato rasente rassegna rastrello rata ravveduto reale recepire recinto
recluta recondito recupero reddito redimere regalato registro regola regresso
relazione remare remoto renna replica reprimere reputare resa residente
responso restauro rete retina retorica rettifica revocato riassunto ribadire
ribelle ribrezzo ricarica ricco ricevere riciclato ricordo ricreduto ridicolo
ridurre rifasare riflesso riforma rifugio rigare rigettato righello rilassato
rilevato rimanere rimbalzo rimedio rimorchio rinascita rincaro rinforzo rinnovo
rinomato rinsavito rintocco rinuncia rinvenire riparato ripetuto ripieno
riportare ripresa ripulire risata rischio riserva risibile riso rispetto
ristoro risultato risvolto ritardo ritegno ritmico ritrovo riunione riva
riverso rivincita rivolto rizoma roba robotico robusto roccia roco rodaggio
rodere roditore rogito rollio romantico rompere ronzio rosolare rospo rotante
rotondo rotula rovescio rubizzo rubrica ruga rullino rumine rumoroso ruolo rupe
russare rustico sabato sabbiare sabotato sagoma salasso saldatura salgemma
salivare salmone salone saltare saluto salvo sapere sapido saporito saraceno
sarcasmo sarto sassoso satellite satira satollo saturno savana savio saziato
sbadiglio sbalzo sbancato sbarra sbattere sbavare sbendare sbirciare sbloccato
sbocciato sbrinare sbruffone sbuffare scabroso scadenza scala scambiare
scandalo scapola scarso scatenare scavato scelto scenico scettro scheda schiena
sciarpa scienza scindere scippo sciroppo scivolo sclerare scodella scolpito
scomparto sconforto scoprire scorta scossone scozzese scriba scrollare
scrutinio scuderia scultore scuola scuro scusare sdebitare sdoganare seccatura
secondo sedano seggiola segnalato segregato seguito selciato selettivo sella
selvaggio semaforo sembrare seme seminato sempre senso sentire sepolto sequenza
serata serbato sereno serio serpente serraglio servire sestina setola settimana
sfacelo sfaldare sfamato sfarzoso sfaticato sfera sfida sfilato sfinge sfocato
sfoderare sfogo sfoltire sforzato sfratto sfruttato sfuggito sfumare sfuso
sgabello sgarbato sgonfiare sgorbio sgrassato sguardo sibilo siccome sierra
sigla signore silenzio sillaba simbolo simpatico simulato sinfonia singolo
sinistro sino sintesi sinusoide sipario sisma sistole situato slitta slogatura
sloveno smarrito smemorato smentito smeraldo smilzo smontare smottato smussato
snellire snervato snodo sobbalzo sobrio soccorso sociale sodale soffitto sogno
soldato solenne solido sollazzo solo solubile solvente somatico somma sonda
sonetto sonnifero sopire soppeso sopra sorgere sorpasso sorriso sorso sorteggio
sorvolato sospiro sosta sottile spada spalla spargere spatola spavento spazzola
specie spedire spegnere spelatura speranza spessore spettrale spezzato spia
spigoloso spillato spinoso spirale splendido sportivo sposo spranga sprecare
spronato spruzzo spuntino squillo sradicare srotolato stabile stacco staffa
stagnare stampato stantio starnuto stasera statuto stelo steppa sterzo stiletto
stima stirpe stivale stizzoso stonato storico strappo stregato stridulo
strozzare strutto stuccare stufo stupendo subentro succoso sudore suggerito
sugo sultano suonare superbo supporto surgelato surrogato sussurro sutura
svagare svedese sveglio svelare svenuto svezia sviluppo svista svizzera svolta
svuotare tabacco tabulato tacciare taciturno tale talismano tampone tannino
tara tardivo targato tariffa tarpare tartaruga tasto tattico taverna tavolata
tazza teca tecnico telefono temerario tempo temuto tendone tenero tensione
tentacolo teorema terme terrazzo terzetto tesi tesserato testato tetro tettoia
tifare tigella timbro tinto tipico tipografo tiraggio tiro titanio titolo
titubante tizio tizzone toccare tollerare tolto tombola tomo tonfo tonsilla
topazio topologia toppa torba tornare torrone tortora toscano tossire tostatura
totano trabocco trachea trafila tragedia tralcio tramonto transito trapano
trarre trasloco trattato trave treccia tremolio trespolo tributo tricheco
trifoglio trillo trincea trio tristezza triturato trivella tromba trono troppo
trottola trovare truccato tubatura tuffato tulipano tumulto tunisia turbare
turchino tuta tutela ubicato uccello uccisore udire uditivo uffa ufficio uguale
ulisse ultimato umano umile umorismo uncinetto ungere ungherese unicorno
unificato unisono unitario unte uovo upupa uragano urgenza urlo usanza usato
uscito usignolo usuraio utensile utilizzo utopia vacante vaccinato vagabondo
vagliato valanga valgo valico valletta valoroso valutare valvola vampata
vangare vanitoso vano vantaggio vanvera vapore varano varcato variante vasca
vedetta vedova veduto vegetale veicolo velcro velina velluto veloce venato
vendemmia vento verace verbale vergogna verifica vero verruca verticale vescica
vessillo vestale veterano vetrina vetusto viandante vibrante vicenda vichingo
vicinanza vidimare vigilia vigneto vigore vile villano vimini vincitore viola
vipera virgola virologo virulento viscoso visione vispo vissuto visura vita
vitello vittima vivanda vivido viziare voce voga volatile volere volpe voragine
vulcano zampogna zanna zappato zattera zavorra zefiro zelante zelo zenzero
zerbino zibetto zinco zircone zitto zolla zotico zucchero zufolo zulu zuppa
"""

_PORTUGUESE = """
abacate abaixo abalar abater abduzir abelha aberto abismo abotoar abranger
abreviar abrigar abrupto absinto absoluto absurdo abutre acabado acalmar
acampar acanhar acaso aceitar acelerar acenar acervo acessar acetona achatar
acidez acima acionado acirrar aclamar aclive acolhida acomodar acoplar acordar
acumular acusador adaptar adega adentro adepto adequar aderente adesivo adeus
adiante aditivo adjetivo adjunto admirar adorar adquirir adubo adverso advogado
aeronave afastar aferir afetivo afinador afivelar aflito afluente afrontar
agachar agarrar agasalho agenciar agilizar agiota agitado agora agradar agreste
agrupar aguardar agulha ajoelhar ajudar ajustar alameda alarme alastrar
alavanca albergue albino alcatra aldeia alecrim alegria alertar alface alfinete
algum alheio aliar alicate alienar alinhar aliviar almofada alocar alpiste
alterar altitude alucinar alugar aluno alusivo alvo amaciar amador amarelo
amassar ambas ambiente ameixa amenizar amido amistoso amizade amolador amontoar
amoroso amostra amparar ampliar ampola anagrama analisar anarquia anatomia
andaime anel anexo angular animar anjo anomalia anotado ansioso anterior
anuidade anunciar anzol apagador apalpar apanhado apego apelido apertada apesar
apetite apito aplauso aplicada apoio apontar aposta aprendiz aprovar aquecer
arame aranha arara arcada ardente areia arejar arenito aresta argiloso argola
arma arquivo arraial arrebate arriscar arroba arrumar arsenal arterial artigo
arvoredo asfaltar asilado aspirar assador assinar assoalho assunto astral
atacado atadura atalho atarefar atear atender aterro ateu atingir atirador
ativo atoleiro atracar atrevido atriz atual atum auditor aumentar aura aurora
autismo autoria autuar avaliar avante avaria avental avesso aviador avisar
avulso axila azarar azedo azeite azulejo babar babosa bacalhau bacharel bacia
bagagem baiano bailar baioneta bairro baixista bajular baleia baliza balsa
banal bandeira banho banir banquete barato barbado baronesa barraca barulho
baseado bastante batata batedor batida batom batucar baunilha beber beijo
beirada beisebol beldade beleza belga beliscar bendito bengala benzer berimbau
berlinda berro besouro bexiga bezerro bico bicudo bienal bifocal bifurcar
bigorna bilhete bimestre bimotor biologia biombo biosfera bipolar birrento
biscoito bisneto bispo bissexto bitola bizarro blindado bloco bloquear boato
bobagem bocado bocejo bochecha boicotar bolada boletim bolha bolo bombeiro
bonde boneco bonita borbulha borda boreal borracha bovino boxeador branco brasa
braveza breu briga brilho brincar broa brochura bronzear broto bruxo bucha
budismo bufar bule buraco busca busto buzina cabana cabelo cabide cabo cabrito
cacau cacetada cachorro cacique cadastro cadeado cafezal caiaque caipira
caixote cajado caju calafrio calcular caldeira calibrar calmante calota camada
cambista camisa camomila campanha camuflar canavial cancelar caneta canguru
canhoto canivete canoa cansado cantar canudo capacho capela capinar capotar
capricho captador capuz caracol carbono cardeal careca carimbar carneiro
carpete carreira cartaz carvalho casaco casca casebre castelo casulo catarata
cativar caule causador cautelar cavalo caverna cebola cedilha cegonha celebrar
celular cenoura censo centeio cercar cerrado certeiro cerveja cetim cevada
chacota chaleira chamado chapada charme chatice chave chefe chegada cheiro
cheque chicote chifre chinelo chocalho chover chumbo chutar chuva cicatriz
ciclone cidade cidreira ciente cigana cimento cinto cinza ciranda circuito
cirurgia citar clareza clero clicar clone clube coado coagir cobaia cobertor
cobrar cocada coelho coentro coeso cogumelo coibir coifa coiote colar coleira
colher colidir colmeia colono coluna comando combinar comentar comitiva comover
complexo comum concha condor conectar confuso congelar conhecer conjugar
consumir contrato convite cooperar copeiro copiador copo coquetel coragem
cordial corneta coronha corporal correio cortejo coruja corvo cosseno costela
cotonete couro couve covil cozinha cratera cravo creche credor creme crer
crespo criada criminal crioulo crise criticar crosta crua cruzeiro cubano cueca
cuidado cujo culatra culminar culpar cultura cumprir cunhado cupido curativo
curral cursar curto cuspir custear cutelo damasco datar debater debitar deboche
debulhar decalque decimal declive decote decretar dedal dedicado deduzir defesa
defumar degelo degrau degustar deitado deixar delator delegado delinear delonga
demanda demitir demolido dentista depenado depilar depois depressa depurar
deriva derramar desafio desbotar descanso desenho desfiado desgaste desigual
deslize desmamar desova despesa destaque desviar detalhar detentor detonar
detrito deusa dever devido devotado dezena diagrama dialeto didata difuso
digitar dilatado diluente diminuir dinastia dinheiro diocese direto discreta
disfarce disparo disquete dissipar distante ditador diurno diverso divisor
divulgar dizer dobrador dolorido domador dominado donativo donzela dormente
dorsal dosagem dourado doutor drenagem drible drogaria duelar duende dueto
duplo duquesa durante duvidoso eclodir ecoar ecologia edificar edital educado
efeito efetivar ejetar elaborar eleger eleitor elenco elevador eliminar elogiar
embargo embolado embrulho embutido emenda emergir emissor empatia empenho
empinado empolgar emprego empurrar emulador encaixe encenado enchente encontro
endeusar endossar enfaixar enfeite enfim engajado engenho englobar engomado
engraxar enguia enjoar enlatar enquanto enraizar enrolado enrugar ensaio
enseada ensino ensopado entanto enteado entidade entortar entrada entulho
envergar enviado envolver enxame enxerto enxofre enxuto epiderme equipar ereto
erguido errata erva ervilha esbanjar esbelto escama escola escrita escuta
esfinge esfolar esfregar esfumado esgrima esmalte espanto espelho espiga
esponja espreita espumar esquerda estaca esteira esticar estofado estrela
estudo esvaziar etanol etiqueta euforia europeu evacuar evaporar evasivo
eventual evidente evoluir exagero exalar examinar exato exausto excesso excitar
exclamar executar exemplo exibir exigente exonerar expandir expelir expirar
explanar exposto expresso expulsar externo extinto extrato fabricar fabuloso
faceta facial fada fadiga faixa falar falta familiar fandango fanfarra fantoche
fardado farelo farinha farofa farpa fartura fatia fator favorita faxina fazenda
fechado feijoada feirante felino feminino fenda feno fera feriado ferrugem
ferver festejar fetal feudal fiapo fibrose ficar ficheiro figurado fileira
filho filme filtrar firmeza fisgada fissura fita fivela fixador fixo flacidez
flamingo flanela flechada flora flutuar fluxo focal focinho fofocar fogo
foguete foice folgado folheto forjar formiga forno forte fosco fossa fragata
fralda frango frasco fraterno freira frente fretar frieza friso fritura fronha
frustrar fruteira fugir fulano fuligem fundar fungo funil furador furioso
futebol gabarito gabinete gado gaiato gaiola gaivota galega galho galinha
galocha ganhar garagem garfo gargalo garimpo garoupa garrafa gasoduto gasto
gata gatilho gaveta gazela gelado geleia gelo gemada gemer gemido generoso
gengiva genial genoma genro geologia gerador germinar gesso gestor ginasta
gincana gingado girafa girino glacial glicose global glorioso goela goiaba
golfe golpear gordura gorjeta gorro gostoso goteira governar gracejo gradual
grafite gralha grampo granada gratuito graveto graxa grego grelhar greve grilo
grisalho gritaria grosso grotesco grudado grunhido gruta guache guarani
guaxinim guerrear guiar guincho guisado gula guloso guru habitar harmonia haste
haver hectare herdar heresia hesitar hiato hibernar hidratar hiena hino hipismo
hipnose hipoteca hoje holofote homem honesto honrado hormonal hospedar humorado
iate ideia idoso ignorado igreja iguana ileso ilha iludido iluminar ilustrar
imagem imediato imenso imersivo iminente imitador imortal impacto impedir
implante impor imprensa impune imunizar inalador inapto inativo incenso inchar
incidir incluir incolor indeciso indireto indutor ineficaz inerente infantil
infestar infinito inflamar informal infrator ingerir inibido inicial inimigo
injetar inocente inodoro inovador inox inquieto inscrito inseto insistir
inspetor instalar insulto intacto integral intimar intocado intriga invasor
inverno invicto invocar iogurte iraniano ironizar irreal irritado isca isento
isolado isqueiro italiano janeiro jangada janta jararaca jardim jarro jasmim
jato javali jazida jejum joaninha joelhada jogador joia jornal jorrar jovem
juba judeu judoca juiz julgador julho jurado jurista juro justa labareda
laboral lacre lactante ladrilho lagarta lagoa laje lamber lamentar laminar
lampejo lanche lapidar lapso laranja lareira largura lasanha lastro lateral
latido lavanda lavoura lavrador laxante lazer lealdade lebre legado legendar
legista leigo leiloar leitura lembrete leme lenhador lentilha leoa lesma leste
letivo letreiro levar leveza levitar liberal libido liderar ligar ligeiro
limitar limoeiro limpador linda linear linhagem liquidez listagem lisura
litoral livro lixa lixeira locador locutor lojista lombo lona longe lontra
lorde lotado loteria loucura lousa louvar luar lucidez lucro luneta lustre
lutador luva macaco macete machado macio madeira madrinha magnata magreza maior
mais malandro malha malote maluco mamilo mamoeiro mamute manada mancha mandato
manequim manhoso manivela manobrar mansa manter manusear mapeado maquinar
marcador maresia marfim margem marinho marmita maroto marquise marreco martelo
marujo mascote masmorra massagem mastigar matagal materno matinal matutar
maxilar medalha medida medusa megafone meiga melancia melhor membro memorial
menino menos mensagem mental merecer mergulho mesada mesclar mesmo mesquita
mestre metade meteoro metragem mexer mexicano micro migalha migrar milagre
milenar milhar mimado minerar minhoca ministro minoria miolo mirante mirtilo
misturar mocidade moderno modular moeda moer moinho moita moldura moleza molho
molinete molusco montanha moqueca morango morcego mordomo morena mosaico
mosquete mostarda motel motim moto motriz muda muito mulata mulher multar
mundial munido muralha murcho muscular museu musical nacional nadador naja
namoro narina narrado nascer nativa natureza navalha navegar navio neblina
nebuloso negativa negociar negrito nervoso neta neural nevasca nevoeiro ninar
ninho nitidez nivelar nobreza noite noiva nomear nominal nordeste nortear notar
noticiar noturno novelo novilho novo nublado nudez numeral nupcial nutrir nuvem
obcecado obedecer objetivo obrigado obscuro obstetra obter obturar ocidente
ocioso ocorrer oculista ocupado ofegante ofensiva oferenda oficina ofuscado
ogiva olaria oleoso olhar oliveira ombro omelete omisso omitir ondulado oneroso
ontem opcional operador oponente oportuno oposto orar orbitar ordem ordinal
orfanato orgasmo orgulho oriental origem oriundo orla ortodoxo orvalho oscilar
ossada osso ostentar otimismo ousadia outono outubro ouvido ovelha ovular
oxidar oxigenar pacato paciente pacote pactuar padaria padrinho pagar pagode
painel pairar paisagem palavra palestra palheta palito palmada palpitar pancada
panela panfleto panqueca pantanal papagaio papelada papiro parafina parcial
pardal parede partida pasmo passado pastel patamar patente patinar patrono
paulada pausar peculiar pedalar pedestre pediatra pedra pegada peitoral peixe
pele pelicano penca pendurar peneira penhasco pensador pente perceber perfeito
pergunta perito permitir perna perplexo persiana pertence peruca pescado
pesquisa pessoa petiscar piada picado piedade pigmento pilastra pilhado pilotar
pimenta pincel pinguim pinha pinote pintar pioneiro pipoca piquete piranha
pires pirueta piscar pistola pitanga pivete planta plaqueta platina plebeu
plumagem pluvial pneu poda poeira poetisa polegada policiar poluente polvilho
pomar pomba ponderar pontaria populoso porta possuir postal pote poupar pouso
povoar praia prancha prato praxe prece predador prefeito premiar prensar
preparar presilha pretexto prevenir prezar primata princesa prisma privado
processo produto profeta proibido projeto prometer propagar prosa protetor
provador publicar pudim pular pulmonar pulseira punhal punir pupilo pureza
puxador quadra quantia quarto quase quebrar queda queijo quente querido quimono
quina quiosque rabanada rabisco rachar racionar radial raiar rainha raio raiva
rajada ralado ramal ranger ranhura rapadura rapel rapidez raposa raquete
raridade rasante rascunho rasgar raspador rasteira rasurar ratazana ratoeira
realeza reanimar reaver rebaixar rebelde rebolar recado recente recheio recibo
recordar recrutar recuar rede redimir redonda reduzida reenvio refinar refletir
refogar refresco refugiar regalia regime regra reinado reitor rejeitar relativo
remador remendo remorso renovado reparo repelir repleto repolho represa
repudiar requerer resenha resfriar resgatar residir resolver respeito ressaca
restante resumir retalho reter retirar retomada retratar revelar revisor
revolta riacho rica rigidez rigoroso rimar ringue risada risco risonho robalo
rochedo rodada rodeio rodovia roedor roleta romano roncar rosado roseira rosto
rota roteiro rotina rotular rouco roupa roxo rubro rugido rugoso ruivo rumo
rupestre russo sabor saciar sacola sacudir sadio safira saga sagrada saibro
salada saleiro salgado saliva salpicar salsicha saltar salvador sambar samurai
sanar sanfona sangue sanidade sapato sarda sargento sarjeta saturar saudade
saxofone sazonal secar secular seda sedento sediado sedoso sedutor segmento
segredo segundo seiva seleto selvagem semanal semente senador senhor sensual
sentado separado sereia seringa serra servo setembro setor sigilo silhueta
silicone simetria simpatia simular sinal sincero singular sinopse sintonia
sirene siri situado soberano sobra socorro sogro soja solda soletrar solteiro
sombrio sonata sondar sonegar sonhador sono soprano soquete sorrir sorteio
sossego sotaque soterrar sovado sozinho suavizar subida submerso subsolo
subtrair sucata sucesso suco sudeste sufixo sugador sugerir sujeito sulfato
sumir suor superior suplicar suposto suprimir surdina surfista surpresa surreal
surtir suspiro sustento tabela tablete tabuada tacho tagarela talher talo
talvez tamanho tamborim tampa tangente tanto tapar tapioca tardio tarefa tarja
tarraxa tatuagem taurino taxativo taxista teatral tecer tecido teclado tedioso
teia teimar telefone telhado tempero tenente tensor tentar termal terno terreno
tese tesoura testado teto textura texugo tiara tigela tijolo timbrar timidez
tingido tinteiro tiragem titular toalha tocha tolerar tolice tomada tomilho
tonel tontura topete tora torcido torneio torque torrada torto tostar touca
toupeira toxina trabalho tracejar tradutor trafegar trajeto trama trancar trapo
traseiro tratador travar treino tremer trepidar trevo triagem tribo triciclo
tridente trilogia trindade triplo triturar triunfal trocar trombeta trova
trunfo truque tubular tucano tudo tulipa tupi turbo turma turquesa tutelar
tutorial uivar umbigo unha unidade uniforme urologia urso urtiga urubu usado
usina usufruir vacina vadiar vagaroso vaidoso vala valente validade valores
vantagem vaqueiro varanda vareta varrer vascular vasilha vassoura vazar vazio
veado vedar vegetar veicular veleiro velhice veludo vencedor vendaval venerar
ventre verbal verdade vereador vergonha vermelho verniz versar vertente vespa
vestido vetorial viaduto viagem viajar viatura vibrador videira vidraria viela
viga vigente vigiar vigorar vilarejo vinco vinheta vinil violeta virada virtude
visitar visto vitral viveiro vizinho voador voar vogal volante voleibol
voltagem volumoso vontade vulto vuvuzela xadrez xarope xeque xeretar xerife
xingar zangado zarpar zebu zelador zombar zoologia zumbido
"""

_SPANISH = """
ábaco abdomen abeja abierto abogado abono aborto abrazo abrir abuelo abuso
acabar academia acceso acción aceite acelga acento aceptar ácido aclarar acné
acoger acoso activo acto actriz actuar acudir acuerdo acusar adicto admitir
adoptar adorno aduana adulto aéreo afectar afición afinar afirmar ágil agitar
agonía agosto agotar agregar agrio agua agudo águila aguja ahogo ahorro aire
aislar ajedrez ajeno ajuste alacrán alambre alarma alba álbum alcalde aldea
alegre alejar alerta aleta alfiler alga algodón aliado aliento alivio alma
almeja almíbar altar alteza altivo alto altura alumno alzar amable amante
amapola amargo amasar ámbar ámbito ameno amigo amistad amor amparo amplio ancho
anciano ancla andar andén anemia ángulo anillo ánimo anís anotar antena antiguo
antojo anual anular anuncio añadir añejo año apagar aparato apetito apio
aplicar apodo aporte apoyo aprender aprobar apuesta apuro arado araña arar
árbitro árbol arbusto archivo arco arder ardilla arduo área árido aries armonía
arnés aroma arpa arpón arreglo arroz arruga arte artista asa asado asalto
ascenso asegurar aseo asesor asiento asilo asistir asno asombro áspero astilla
astro astuto asumir asunto atajo ataque atar atento ateo ático atleta átomo
atraer atroz atún audaz audio auge aula aumento ausente autor aval avance avaro
ave avellana avena avestruz avión aviso ayer ayuda ayuno azafrán azar azote
azúcar azufre azul baba babor bache bahía baile bajar balanza balcón balde
bambú banco banda baño barba barco barniz barro báscula bastón basura batalla
batería batir batuta baúl bazar bebé bebida bello besar beso bestia bicho bien
bingo blanco bloque blusa boa bobina bobo boca bocina boda bodega boina bola
bolero bolsa bomba bondad bonito bono bonsái borde borrar bosque bote botín
bóveda bozal bravo brazo brecha breve brillo brinco brisa broca broma bronce
brote bruja brusco bruto buceo bucle bueno buey bufanda bufón búho buitre bulto
burbuja burla burro buscar butaca buzón caballo cabeza cabina cabra cacao
cadáver cadena caer café caída caimán caja cajón cal calamar calcio caldo
calidad calle calma calor calvo cama cambio camello camino campo cáncer candil
canela canguro canica canto caña cañón caoba caos capaz capitán capote captar
capucha cara carbón cárcel careta carga cariño carne carpeta carro carta casa
casco casero caspa castor catorce catre caudal causa cazo cebolla ceder cedro
celda célebre celoso célula cemento ceniza centro cerca cerdo cereza cero
cerrar certeza césped cetro chacal chaleco champú chancla chapa charla chico
chiste chivo choque choza chuleta chupar ciclón ciego cielo cien cierto cifra
cigarro cima cinco cine cinta ciprés circo ciruela cisne cita ciudad clamor
clan claro clase clave cliente clima clínica cobre cocción cochino cocina coco
código codo cofre coger cohete cojín cojo cola colcha colegio colgar colina
collar colmo columna combate comer comida cómodo compra conde conejo conga
conocer consejo contar copa copia corazón corbata corcho cordón corona correr
coser cosmos costa cráneo cráter crear crecer creído crema cría crimen cripta
crisis cromo crónica croqueta crudo cruz cuadro cuarto cuatro cubo cubrir
cuchara cuello cuento cuerda cuesta cueva cuidar culebra culpa culto cumbre
cumplir cuna cuneta cuota cupón cúpula curar curioso curso curva cutis dama
danza dar dardo dátil deber débil década decir dedo defensa definir dejar
delfín delgado delito demora denso dental deporte derecho derrota desayuno
deseo desfile desnudo destino desvío detalle detener deuda día diablo diadema
diamante diana diario dibujo dictar diente dieta diez difícil digno dilema
diluir dinero directo dirigir disco diseño disfraz diva divino doble doce dolor
domingo don donar dorado dormir dorso dos dosis dragón droga ducha duda duelo
dueño dulce dúo duque durar dureza duro ébano ebrio echar eco ecuador edad
edición edificio editor educar efecto eficaz eje ejemplo elefante elegir
elemento elevar elipse élite elixir elogio eludir embudo emitir emoción empate
empeño empleo empresa enano encargo enchufe encía enemigo enero enfado enfermo
engaño enigma enlace enorme enredo ensayo enseñar entero entrar envase envío
época equipo erizo escala escena escolar escribir escudo esencia esfera
esfuerzo espada espejo espía esposa espuma esquí estar este estilo estufa etapa
eterno ética etnia evadir evaluar evento evitar exacto examen exceso excusa
exento exigir exilio existir éxito experto explicar exponer extremo fábrica
fábula fachada fácil factor faena faja falda fallo falso faltar fama familia
famoso faraón farmacia farol farsa fase fatiga fauna favor fax febrero fecha
feliz feo feria feroz fértil fervor festín fiable fianza fiar fibra ficción
ficha fideo fiebre fiel fiera fiesta figura fijar fijo fila filete filial
filtro fin finca fingir finito firma flaco flauta flecha flor flota fluir flujo
flúor fobia foca fogata fogón folio folleto fondo forma forro fortuna forzar
fosa foto fracaso frágil franja frase fraude freír freno fresa frío frito fruta
fuego fuente fuerza fuga fumar función funda furgón furia fusil fútbol futuro
gacela gafas gaita gajo gala galería gallo gamba ganar gancho ganga ganso
garaje garza gasolina gastar gato gavilán gemelo gemir gen género genio gente
geranio gerente germen gesto gigante gimnasio girar giro glaciar globo gloria
gol golfo goloso golpe goma gordo gorila gorra gota goteo gozar grada gráfico
grano grasa gratis grave grieta grillo gripe gris grito grosor grúa grueso
grumo grupo guante guapo guardia guerra guía guiño guion guiso guitarra gusano
gustar haber hábil hablar hacer hacha hada hallar hamaca harina haz hazaña
hebilla hebra hecho helado helio hembra herir hermano héroe hervir hielo hierro
hígado higiene hijo himno historia hocico hogar hoguera hoja hombre hongo honor
honra hora hormiga horno hostil hoyo hueco huelga huerta hueso huevo huida huir
humano húmedo humilde humo hundir huracán hurto icono ideal idioma ídolo
iglesia iglú igual ilegal ilusión imagen imán imitar impar imperio imponer
impulso incapaz índice inerte infiel informe ingenio inicio inmenso inmune
innato insecto instante interés íntimo intuir inútil invierno ira iris ironía
isla islote jabalí jabón jamón jarabe jardín jarra jaula jazmín jefe jeringa
jinete jornada joroba joven joya juerga jueves juez jugador jugo juguete juicio
junco jungla junio juntar júpiter jurar justo juvenil juzgar kilo koala labio
lacio lacra lado ladrón lagarto lágrima laguna laico lamer lámina lámpara lana
lancha langosta lanza lápiz largo larva lástima lata látex latir laurel lavar
lazo leal lección leche lector leer legión legumbre lejano lengua lento leña
león leopardo lesión letal letra leve leyenda libertad libro licor líder lidiar
lienzo liga ligero lima límite limón limpio lince lindo línea lingote lino
linterna líquido liso lista litera litio litro llaga llama llanto llave llegar
llenar llevar llorar llover lluvia lobo loción loco locura lógica logro lombriz
lomo lonja lote lucha lucir lugar lujo luna lunes lupa lustro luto luz maceta
macho madera madre maduro maestro mafia magia mago maíz maldad maleta malla
malo mamá mambo mamut manco mando manejar manga maniquí manjar mano manso manta
mañana mapa máquina mar marco marea marfil margen marido mármol marrón martes
marzo masa máscara masivo matar materia matiz matriz máximo mayor mazorca mecha
medalla medio médula mejilla mejor melena melón memoria menor mensaje mente
menú mercado merengue mérito mes mesón meta meter método metro mezcla miedo
miel miembro miga mil milagro militar millón mimo mina minero mínimo minuto
miope mirar misa miseria misil mismo mitad mito mochila moción moda modelo moho
mojar molde moler molino momento momia monarca moneda monja monto moño morada
morder moreno morir morro morsa mortal mosca mostrar motivo mover móvil mozo
mucho mudar mueble muela muerte muestra mugre mujer mula muleta multa mundo
muñeca mural muro músculo museo musgo música muslo nácar nación nadar naipe
naranja nariz narrar nasal natal nativo natural náusea naval nave navidad necio
néctar negar negocio negro neón nervio neto neutro nevar nevera nicho nido
niebla nieto niñez niño nítido nivel nobleza noche nómina noria norma norte
nota noticia novato novela novio nube nuca núcleo nudillo nudo nuera nueve nuez
nulo número nutria oasis obeso obispo objeto obra obrero observar obtener obvio
oca ocaso océano ochenta ocho ocio ocre octavo octubre oculto ocupar ocurrir
odiar odio odisea oeste ofensa oferta oficio ofrecer ogro oído oír ojo ola
oleada olfato olivo olla olmo olor olvido ombligo onda onza opaco opción ópera
opinar oponer optar óptica opuesto oración orador oral órbita orca orden oreja
órgano orgía orgullo oriente origen orilla oro orquesta oruga osadía oscuro
osezno oso ostra otoño otro oveja óvulo óxido oxígeno oyente ozono pacto padre
paella página pago país pájaro palabra palco paleta pálido palma paloma palpar
pan panal pánico pantera pañuelo papá papel papilla paquete parar parcela pared
parir paro párpado parque párrafo parte pasar paseo pasión paso pasta pata
patio patria pausa pauta pavo payaso peatón pecado pecera pecho pedal pedir
pegar peine pelar peldaño pelea peligro pellejo pelo peluca pena pensar peñón
peón peor pepino pequeño pera percha perder pereza perfil perico perla permiso
perro persona pesa pesca pésimo pestaña pétalo petróleo pez pezuña picar pichón
pie piedra pierna pieza pijama pilar piloto pimienta pino pintor pinza piña
piojo pipa pirata pisar piscina piso pista pitón pizca placa plan plata playa
plaza pleito pleno plomo pluma plural pobre poco poder podio poema poesía poeta
polen policía pollo polvo pomada pomelo pomo pompa poner porción portal posada
poseer posible poste potencia potro pozo prado precoz pregunta premio prensa
preso previo primo príncipe prisión privar proa probar proceso producto proeza
profesor programa prole promesa pronto propio próximo prueba público puchero
pudor pueblo puerta puesto pulga pulir pulmón pulpo pulso puma punto puñal puño
pupa pupila puré quedar queja quemar querer queso quieto química quince quitar
rábano rabia rabo ración radical raíz rama rampa rancho rango rapaz rápido
rapto rasgo raspa rato rayo raza razón reacción realidad rebaño rebote recaer
receta rechazo recoger recreo recto recurso red redondo reducir reflejo reforma
refrán refugio regalo regir regla regreso rehén reino reír reja relato relevo
relieve relleno reloj remar remedio remo rencor rendir renta reparto repetir
reposo reptil res rescate resina respeto resto resumen retiro retorno retrato
reunir revés revista rey rezar rico riego rienda riesgo rifa rígido rigor
rincón riñón río riqueza risa ritmo rito rizo roble roce rociar rodar rodeo
rodilla roer rojizo rojo romero romper ron ronco ronda ropa ropero rosa rosca
rostro rotar rubí rubor rudo rueda rugir ruido ruina ruleta rulo rumbo rumor
ruptura ruta rutina sábado saber sabio sable sacar sagaz sagrado sala saldo
salero salir salmón salón salsa salto salud salvar samba sanción sandía sanear
sangre sanidad sano santo sapo saque sardina sartén sastre satán sauna saxofón
sección seco secreto secta sed seguir seis sello selva semana semilla senda
sensor señal señor separar sepia sequía ser serie sermón servir sesenta sesión
seta setenta severo sexo sexto sidra siesta siete siglo signo sílaba silbar
silencio silla símbolo simio sirena sistema sitio situar sobre socio sodio sol
solapa soldado soledad sólido soltar solución sombra sondeo sonido sonoro
sonrisa sopa soplar soporte sordo sorpresa sorteo sostén sótano suave subir
suceso sudor suegra suelo sueño suerte sufrir sujeto sultán sumar superar
suplir suponer supremo sur surco sureño surgir susto sutil tabaco tabique tabla
tabú taco tacto tajo talar talco talento talla talón tamaño tambor tango tanque
tapa tapete tapia tapón taquilla tarde tarea tarifa tarjeta tarot tarro tarta
tatuaje tauro taza tazón teatro techo tecla técnica tejado tejer tejido tela
teléfono tema temor templo tenaz tender tener tenis tenso teoría terapia terco
término ternura terror tesis tesoro testigo tetera texto tez tibio tiburón
tiempo tienda tierra tieso tigre tijera tilde timbre tímido timo tinta tío
típico tipo tira tirón titán títere título tiza toalla tobillo tocar tocino
todo toga toldo tomar tono tonto topar tope toque tórax torero tormenta torneo
toro torpedo torre torso tortuga tos tosco toser tóxico trabajo tractor traer
tráfico trago traje tramo trance trato trauma trazar trébol tregua treinta tren
trepar tres tribu trigo tripa triste triunfo trofeo trompa tronco tropa trote
trozo truco trueno trufa tubería tubo tuerto tumba tumor túnel túnica turbina
turismo turno tutor ubicar úlcera umbral unidad unir universo uno untar uña
urbano urbe urgente urna usar usuario útil utopía uva vaca vacío vacuna vagar
vago vaina vajilla vale válido valle valor válvula vampiro vara variar varón
vaso vecino vector vehículo veinte vejez vela velero veloz vena vencer venda
veneno vengar venir venta venus ver verano verbo verde vereda verja verso
verter vía viaje vibrar vicio víctima vida vídeo vidrio viejo viernes vigor vil
villa vinagre vino viñedo violín viral virgo virtud visor víspera vista
vitamina viudo vivaz vivero vivir vivo volcán volumen volver voraz votar voto
voz vuelo vulgar yacer yate yegua yema yerno yeso yodo yoga yogur zafiro zanja
zapato zarza zona zorro zumo zurdo
"""
# SPDX-SnippetEnd


def _typed(word: str) -> str:
    """A word as it's typed: NFKD, lower case, accents dropped ("éléphant" -> "elephant"). Unique in every list."""
    return "".join(c for c in unicodedata.normalize("NFKD", word).lower() if not unicodedata.combining(c))


WORDLISTS = {name: [unicodedata.normalize("NFKD", w) for w in text.split()]
             for name, text in (("english", _ENGLISH), ("czech", _CZECH), ("french", _FRENCH),
                                ("italian", _ITALIAN), ("portuguese", _PORTUGUESE), ("spanish", _SPANISH))}
WORDLIST = WORDLISTS["english"]
_INDEXES = {name: {_typed(w): i for i, w in enumerate(ws)} for name, ws in WORDLISTS.items()}

# SHA-256 of each list as bitcoin/bips publishes it (bip-0039/<language>.txt: the 2048 words in NFKD, one a line,
# LF, a newline after the last); FORMAT.md section 7. Checked at every start: a copy of this file typed from a
# printout with a slip in a list would otherwise give wrong words without a word of warning.
WORDLIST_SHA256 = {
    "english": "2f5eed53a4727b4bf8880d8f3f199efc90e58503646d9ff8eff3a2ed3b24dbda",
    "czech": "7e80e161c3e93d9554c2efb78d4e3cebf8fc727e9c52e03b83b94406bdcc95fc",
    "french": "ebc3959ab7801a1df6bac4fa7d970652f1df76b683cd2f4003c941c63d517e59",
    "italian": "d392c49fdb700a24cd1fceb237c1f65dcc128f6b34a8aacb58b59384b5c648c2",
    "portuguese": "2685e9c194c82ae67e10ba59d9ea5345a23dc093e92276fc5361f6667d79cd3f",
    "spanish": "46846a5a0139d1e3cb77293e521c2865f7bcdb82c44e8d0a06a2cd0ecba48c0b",
}
for _name, _words in WORDLISTS.items():
    if len(_words) != 2048 or len(_INDEXES[_name]) != 2048 or \
            hashlib.sha256(("\n".join(_words) + "\n").encode()).hexdigest() != WORDLIST_SHA256[_name]:
        raise SystemExit(f"seedcoy.py: its {_name.capitalize()} word list isn't BIP39's (FORMAT.md section 7). This copy "
                         "is damaged or was mistyped: get another one.")


# ---------------------------------------------------------------- BIP39 ----

def entropy_to_words(entropy: bytes, language: str = "english") -> "list[str]":
    words = WORDLISTS[language]
    if len(entropy) not in ENTROPY_LENGTHS:
        raise ValueError("entropy must be 16/20/24/28/32 bytes")
    cs_bits = len(entropy) * 8 // 32
    h = hashlib.sha256(entropy).digest()
    bits = int.from_bytes(entropy, "big") << cs_bits | (h[0] >> (8 - cs_bits))
    n = (len(entropy) * 8 + cs_bits) // 11
    return [words[(bits >> (11 * (n - 1 - i))) & 0x7FF] for i in range(n)]


def words_to_entropy(words: "list[str]", language: str = "english") -> bytes:
    index = _INDEXES[language]
    if len(words) not in WORD_COUNTS:
        raise ValueError(f"expected 12/15/18/21/24 words, got {len(words)}")
    bits = 0
    for i, w in enumerate(words, 1):
        k = _typed(w)
        if k not in index:
            # position only: the word itself may be (part of) the seed
            raise ValueError(f"word #{i} is not in the BIP39 {language.capitalize()} list")
        bits = bits << 11 | index[k]
    total = len(words) * 11
    cs_bits = total // 33
    ent_bits = total - cs_bits
    entropy = (bits >> cs_bits).to_bytes(ent_bits // 8, "big")
    checksum = bits & ((1 << cs_bits) - 1)
    if hashlib.sha256(entropy).digest()[0] >> (8 - cs_bits) != checksum:
        raise ValueError("checksum mismatch - check the words. If every word is right, this isn't "
                         "a BIP39 phrase (an Electrum phrase, for example).")
    return entropy


def normalize_words(s: str) -> "list[str]":
    return unicodedata.normalize("NFKD", s).lower().split()


def languages_of(words: "list[str]") -> "list[str]":
    """The lists that have every one of these words (typed with or without accents)."""
    return [name for name in LANGUAGES if all(_typed(w) in _INDEXES[name] for w in words)]


# ------------------------------------------------------------- Argon2id ----

class NoArgon2(ValueError):
    pass


class _Unavailable(Exception):
    pass


def _argon2_cryptography(pw: bytes, salt: bytes, m_kib: int) -> bytes:
    try:
        from cryptography.exceptions import UnsupportedAlgorithm
        from cryptography.hazmat.primitives.kdf.argon2 import Argon2id
    except ImportError:
        raise _Unavailable("cryptography >= 44 isn't installed") from None
    except Exception as e:  # installed, but broken
        raise _Unavailable(f"cryptography doesn't load ({type(e).__name__})") from None
    try:
        return Argon2id(salt=salt, length=KEY_LEN, iterations=ARGON_T,
                        lanes=ARGON_P, memory_cost=m_kib).derive(pw)
    except UnsupportedAlgorithm:
        raise _Unavailable("this cryptography build has no Argon2id") from None


def _argon2_cffi(pw: bytes, salt: bytes, m_kib: int) -> bytes:
    try:
        from argon2.low_level import Type, hash_secret_raw
    except ImportError:
        raise _Unavailable("argon2-cffi isn't installed") from None
    except Exception as e:  # installed, but broken
        raise _Unavailable(f"argon2-cffi doesn't load ({type(e).__name__})") from None
    return hash_secret_raw(pw, salt, time_cost=ARGON_T, memory_cost=m_kib,
                           parallelism=ARGON_P, hash_len=KEY_LEN, type=Type.ID)


def _argon2_builtin(pw: bytes, salt: bytes, m_kib: int) -> bytes:
    # A block is a Python int of 8192 bits: about 1128 bytes with its list slot.
    _note(f"using the slow built-in Argon2id: about {max(1, m_kib // 65536)} minute(s) and "
          f"{m_kib * 1128 // 1_000_000} MB of memory")
    return argon2id_builtin(pw, salt, ARGON_T, m_kib, KEY_LEN)


def _note(msg: str) -> None:
    print(f"({msg})", file=sys.stderr, flush=True)


# Tried in this order; all give the same bytes.
KDF_BACKENDS = (("cryptography", _argon2_cryptography), ("argon2-cffi", _argon2_cffi),
                ("built-in", _argon2_builtin))
kdf_used = None  # name of the backend the last derive_key() used
builtin_only = False  # --builtin


def _argon2(pw: bytes, salt: bytes, m_kib: int) -> bytes:
    """Argon2id at a version's parameters (32 bytes), from the first backend that works."""
    global kdf_used
    why = []
    for name, kdf in KDF_BACKENDS:
        if builtin_only and name != "built-in":
            continue
        try:
            key = kdf(pw, salt, m_kib)
        except _Unavailable as e:
            why.append(f"{name}: {e}")
            continue
        except Exception as e:
            # A package that changed or broke must not stop a recovery the built-in code can do.
            # Only the type: the message could echo input.
            if name == "built-in":
                raise
            _note(f"{name}'s Argon2id failed ({type(e).__name__}): trying the next one")
            why.append(f"{name}: failed ({type(e).__name__})")
            continue
        kdf_used = name
        return key
    raise NoArgon2("no Argon2id available (" + "; ".join(why) + ")")


def word_form(n: str) -> "str | None":
    """A word password (FORMAT.md section 2: two or more words of only A-Z and a-z, separated by spaces, any number of
    them) as the key reads it, in lower case with single spaces; None if n isn't one."""
    if all(c == " " or "a" <= c <= "z" or "A" <= c <= "Z" for c in n) and len(n.split(" ")) - n.split(" ").count("") >= 2:
        return " ".join(w for w in n.split(" ") if w).lower()
    return None


def password_bytes(password: str) -> bytes:
    """P of FORMAT.md, as UTF-8: the password NFKD-normalized, and a word password in lower case, single-spaced."""
    n = unicodedata.normalize("NFKD", password)
    p = (word_form(n) or n).encode("utf-8")
    if not p:
        raise ValueError("the password is empty")
    return p


# Characters that show nothing on paper but aren't of a category Python calls control or format: the combining
# grapheme joiner, the Hangul fillers, Khmer's inherent vowels, the variation selectors and the braille blank.
_BLANK = {0x034F, 0x115F, 0x1160, 0x17B4, 0x17B5, 0x2800, 0x3164, 0xFFA0,
          *range(0x180B, 0x1810), *range(0xFE00, 0xFE10), *range(0xE0100, 0xE01F0)}


def invisible_in(password: str) -> bool:
    """Whether the key would depend on a character nobody can see on paper: a tab, a zero-width space, a space other
    than the ordinary one. After NFKD, which makes a no-break space an ordinary one."""
    return any(c != " " and (unicodedata.category(c) in ("Cc", "Cf", "Cn", "Co", "Cs", "Zl", "Zp", "Zs") or ord(c) in _BLANK)
               for c in unicodedata.normalize("NFKD", password))


def app_can_type(password: str) -> bool:
    """Whether the app's keyboard can type a password with this key (KeyboardLayout.typeable, MAX_LENGTH)."""
    p = unicodedata.normalize("NFC", unicodedata.normalize("NFKD", password))
    p = word_form(p) or p
    return len(p) <= APP_MAX_PASSWORD and all(" " <= c <= "~" or c in NFKD_CHECK_TEXT for c in p)


APP_MAX_PASSWORD = 128


def derive_key(password: str, fmt: Format = CURRENT) -> bytes:
    """K of FORMAT.md."""
    return _argon2(password_bytes(password), fmt.salt, fmt.m_kib)


# -------------------------------------------------------------- Feistel ----

def _f(fmt: Format, key: bytes, n: int, i: int, x: bytes) -> bytes:
    """F(i, X): the round function, h = n / 2 bytes of HMAC-SHA256."""
    return hmac.new(key, fmt.round_label + bytes((n, i)) + x, hashlib.sha256).digest()[: n // 2]


def _xor(a: bytes, b: bytes) -> bytes:
    # Not zip(strict=True): that needs Python 3.10, and this file runs on 3.9 (MIN_PYTHON).
    if len(a) != len(b):
        raise ValueError("_xor: lengths differ")
    return bytes(x ^ y for x, y in zip(a, b))


def mask_entropy(entropy: bytes, key: bytes, fmt: Format = CURRENT) -> bytes:
    n = len(entropy)
    if n not in ENTROPY_LENGTHS or len(key) != KEY_LEN:
        raise ValueError("bad entropy or key length")
    h = n // 2
    left, right = entropy[:h], entropy[h:]
    for i in range(ROUNDS):
        left, right = right, _xor(left, _f(fmt, key, n, i, right))
    return left + right


def unmask_entropy(masked: bytes, key: bytes, fmt: Format = CURRENT) -> bytes:
    n = len(masked)
    if n not in ENTROPY_LENGTHS or len(key) != KEY_LEN:
        raise ValueError("bad entropy or key length")
    h = n // 2
    left, right = masked[:h], masked[h:]
    for i in reversed(range(ROUNDS)):
        left, right = _xor(right, _f(fmt, key, n, i, left)), left
    return left + right


def mask(words: "list[str]", password: str, fmt: Format = CURRENT, language: str = "english") -> "list[str]":
    """The masked words, in the same list as the phrase."""
    return entropy_to_words(mask_entropy(words_to_entropy(words, language), derive_key(password, fmt), fmt), language)


def unmask(words: "list[str]", password: str, fmt: Format = CURRENT, language: str = "english") -> "list[str]":
    return entropy_to_words(unmask_entropy(words_to_entropy(words, language), derive_key(password, fmt), fmt),
                            language)


def check_code(masked: bytes, key: bytes, fmt: Format = CURRENT) -> str:
    """C of FORMAT.md: 20 bits of HMAC-SHA256(K, "seedcoy-v2-check" | n | M), as 4 characters."""
    if len(masked) not in ENTROPY_LENGTHS or len(key) != KEY_LEN:
        raise ValueError("bad entropy or key length")
    mac = hmac.new(key, fmt.check_label + bytes((len(masked),)) + masked, hashlib.sha256).digest()
    v = int.from_bytes(mac[:3], "big") >> 4
    return "".join(CHECK_ALPHABET[(v >> (5 * (3 - i))) & 31] for i in range(4))


def read_check_code(s: str) -> str:
    """A check code as typed: any case, spaces or a dash anywhere, O for 0, I or L for 1. Raises if it isn't one."""
    t = "".join(c for c in s.upper() if c not in " -").replace("O", "0").replace("I", "1").replace("L", "1")
    if len(t) != 4 or any(c not in CHECK_ALPHABET for c in t):
        raise ValueError("a check code is 4 letters and digits, such as 7K3Q (never U; O is read as 0, I and L as 1)")
    return t


def fingerprint(entropy: bytes) -> str:
    """Not used by the format. Only for tests: tells two phrases apart without showing them."""
    return hashlib.sha256(b"seedcoy-fp" + entropy).hexdigest()[:8]


# ------------------------------------------------------------ self-test ----

# A known answer, the app's as well (rows "selftest" of argon2-vectors.tsv and feistel-v2-vectors.tsv): Argon2id of
# this password at a quarter of v2's memory (the same code, a quarter of the wait), then v2's Feistel network and
# check code over these words, must give exactly these. A backend or a device that computes something else fails.
SELFTEST_PASSWORD = "seedcoy selftest"
SELFTEST_M_KIB = 65536
SELFTEST_WORDS = ("abandon abandon abandon abandon abandon abandon "
                  "abandon abandon abandon abandon abandon about").split()
SELFTEST_MASKED = "hood east gym pioneer zero leader cool benefit diary primary promote mushroom".split()
SELFTEST_CHECK = "WVE1"


# The other known answer: every non-ASCII character the app's keyboard types (KeyboardLayout.typeable, in code point
# order; a Kotlin test checks they're the same), through NFKD and UTF-8, must hash to this. Python's NFKD and the
# phone's both make P (FORMAT.md section 2), and a phrase masked where they differ unmasks only there.
NFKD_CHECK_TEXT = "£¥§°ÀÁÂÃÄÅÆÇÈÉÊËÌÍÎÏÑÒÓÔÕÖØÙÚÛÜÝßàáâãäåæçèéêëìíîïñòóôõöøùúûüýÿĄąĆćČčĐđĘęĚěŁłŃńŇňŒœŘřŚśŠšŤťŮůŸŹźŻżŽž€"
NFKD_CHECK_SHA256 = "a640a28bb0ecb1110d09da1d0e5e6e71074aeaabc2c33ff73f6245cf1d76319b"


def _self_test_key() -> bytes:
    return _argon2(password_bytes(SELFTEST_PASSWORD), V2.salt, SELFTEST_M_KIB)


def nfkd_self_test() -> bool:
    return hashlib.sha256(unicodedata.normalize("NFKD", NFKD_CHECK_TEXT).encode()).hexdigest() == NFKD_CHECK_SHA256


def self_test() -> bool:
    if not nfkd_self_test():
        return False
    key = _self_test_key()
    e = words_to_entropy(SELFTEST_WORDS)
    m = mask_entropy(e, key)
    return entropy_to_words(m) == SELFTEST_MASKED and unmask_entropy(m, key) == e and \
        check_code(m, key) == SELFTEST_CHECK


# -------------------------------------------------------------- vectors ----

def _stream(label: str):
    """Deterministic bytes for vectors: SHA-256 of a label and a counter."""
    i = 0
    while True:
        yield from hashlib.sha256(f"seedcoy-vectors/{label}/{i}".encode()).digest()
        i += 1


def _take(gen, n: int) -> bytes:
    return bytes(next(gen) for _ in range(n))


def _argon2_general(pw, salt, t, m_kib, p, length, secret=b"", ad=b""):
    """Argon2id with every parameter, for the vector file only (needs cryptography >= 44)."""
    from cryptography.hazmat.primitives.kdf.argon2 import Argon2id
    kw = {}
    if secret:
        kw["secret"] = secret
    if ad:
        kw["ad"] = ad
    return Argon2id(salt=salt, length=length, iterations=t, lanes=p, memory_cost=m_kib, **kw).derive(pw)


# RFC 9106 section 5.3, Argon2id.
RFC9106_TAG = "0d640df58d78766c08c037a34a8b53c9d01ef0452d75b65eb52520e96b01e659"

V2_ROWS = (
    ("zero-12", "english", SELFTEST_PASSWORD, " ".join(SELFTEST_WORDS)),
    ("words", "english", "angry crater lizard sample orbit velvet donkey frame", None),
    ("nfkd-composed", "english", "pässwörd über ß", None),
    # Fully decomposed, written as escapes so no editor recomposes it: the same P and key as the composed row.
    ("nfkd-decomposed", "english", "pa\u0308sswo\u0308rd u\u0308ber \u00df", None),
    ("czech", "czech", "angry crater lizard sample orbit velvet donkey frame", None),
    ("french", "french", "angry crater lizard sample orbit velvet donkey frame", None),
    ("italian", "italian", "angry crater lizard sample orbit velvet donkey frame", None),
    ("portuguese", "portuguese", "angry crater lizard sample orbit velvet donkey frame", None),
    ("spanish", "spanish", "angry crater lizard sample orbit velvet donkey frame", None),
    ("zero-24", "english", "x", "abandon " * 23 + "art"),
    ("ones-24", "spanish", "x", " ".join(entropy_to_words(b"\xff" * 32, "spanish"))),
    ("ascii", "english", "Tr0ub4dor&3 is not enough!", None),
    ("nfkd-compat", "english", "ﬁve ① Ａ", None),
    ("long", "english", "correct horse battery staple " * 4 + "!", None),
    # Word passwords: capitals and spaces don't count (the same key as "words"); anything else is read as typed.
    ("words-capitals", "english", "  Angry CRATER  lizard Sample orbit velvet   donkey frame ", None),
    ("words-one", "english", "Angry", None),
    ("words-digit", "english", "Angry crater 7", None),
    ("words-accent", "english", "Angry crate\u0301r", None),
    ("words-fullwidth", "english", "\uff21ngry crater", None),
    # NFKD before the word rule: a no-break and an ideographic space become spaces, ligatures letters.
    ("words-nbsp", "english", "angry\u00a0crater\u3000lizard", None),
    ("words-ligature", "english", "\ufb01ne \ufb02ag", None),
)


def write_vectors(root: str) -> None:
    """Rewrites vectors/*.tsv (except bip39-vectors.tsv) and the Kotlin test vectors."""
    vec = os.path.join(root, "vectors")
    rows_a = []

    # Argon2id: RFC 9106, small parameters (fast tests of every code path), the self-test's and v2's parameters.
    one, two, three, four = b"\x01" * 32, b"\x02" * 16, b"\x03" * 8, b"\x04" * 12
    tag = _argon2_general(one, two, 3, 32, 4, 32, three, four)
    assert tag.hex() == RFC9106_TAG, "this cryptography's Argon2id doesn't give RFC 9106's answer"
    rows_a.append(("rfc9106", one, two, three, four, 3, 32, 4, 32, tag))
    g = _stream("argon2")
    for name, t, m, p, length in (("p1-m8", 1, 8, 1, 32), ("p1-m64-t2", 2, 64, 1, 32), ("p1-m256-t3", 3, 256, 1, 64),
                                  ("p1-m100-len100", 2, 100, 1, 100), ("p2-m64", 2, 64, 2, 32),
                                  ("p3-m96-len16", 1, 96, 3, 16), ("p1-m1024-t1", 1, 1024, 1, 32)):
        pw, salt = _take(g, 1 + next(g) % 40), _take(g, 16)
        rows_a.append((name, pw, salt, b"", b"", t, m, p, length, _argon2_general(pw, salt, t, m, p, length)))
    # Random parameters and inputs, compared with the reference library: lanes, passes, memory that isn't a multiple
    # of 4 lanes, tag lengths around H''s 64-byte step, empty and long passwords, secrets and associated data.
    g = _stream("argon2-random")
    for i in range(48):
        p = 1 + next(g) % 4
        t = 1 + next(g) % 4
        m = 8 * p + next(g) % 120
        length = (4, 16, 31, 32, 33, 63, 64, 65, 100, 127, 128, 129)[next(g) % 12]
        pw, salt = _take(g, next(g) % 90), _take(g, 8 + next(g) % 40)
        secret = _take(g, 1 + next(g) % 40) if next(g) % 3 == 0 else b""
        ad = _take(g, 1 + next(g) % 40) if next(g) % 3 == 0 else b""
        rows_a.append((f"random-{i:02}", pw, salt, secret, ad, t, m, p, length,
                       _argon2_general(pw, salt, t, m, p, length, secret, ad)))
    pw = password_bytes(SELFTEST_PASSWORD)
    selftest_key = _argon2_general(pw, V2.salt, ARGON_T, SELFTEST_M_KIB, ARGON_P, KEY_LEN)
    rows_a.append(("selftest", pw, V2.salt, b"", b"", ARGON_T, SELFTEST_M_KIB, ARGON_P, KEY_LEN, selftest_key))
    # (Both full-size rows are checked against the built-in code by test_seedcoy.py with SEEDCOY_SLOW=1: minutes.)
    pw = password_bytes("angry crater lizard sample orbit velvet donkey frame")
    rows_a.append(("v2", pw, V2.salt, b"", b"", ARGON_T, V2.m_kib, ARGON_P, KEY_LEN,
                   _argon2_general(pw, V2.salt, ARGON_T, V2.m_kib, ARGON_P, KEY_LEN)))
    for r in rows_a[1:4]:
        assert r[7] != 1 or r[9] == argon2id_builtin(r[1], r[2], r[5], r[6], r[8]), "built-in Argon2id disagrees"

    # The core's own SHA-256, HMAC-SHA256 and BLAKE2b, against Python's: random lengths, and those around the block
    # sizes (SHA-256's padding spills over at 56 bytes; HMAC hashes a key longer than 64; BLAKE2b's block is 128).
    rows_h = []
    g = _stream("hash")
    edges = (0, 1, 55, 56, 63, 64, 65, 119, 120, 127, 128, 129, 255, 256, 257)
    for algo in ("sha256", "hmac-sha256", "blake2b"):
        for j in range(len(edges) + 15):
            n = edges[j] if j < len(edges) else next(g) + next(g) % 64
            data = _take(g, n)
            key = b""
            if algo == "hmac-sha256":
                key = _take(g, (0, 1, 32, 63, 64, 65, 131)[j % 7] if j < 14 else next(g) % 140)
            length = 1 + next(g) % 64 if algo == "blake2b" and j % 3 else (64 if algo == "blake2b" else 32)
            if algo == "sha256":
                out = hashlib.sha256(data).digest()
            elif algo == "hmac-sha256":
                out = hmac.new(key, data, hashlib.sha256).digest()
            else:
                out = hashlib.blake2b(data, digest_size=length).digest()
            rows_h.append((f"{algo}-{j:02}", algo, key, data, length, out))

    # v2's Feistel network and check code alone, every length, with edge entropies.
    rows_f2 = []
    g = _stream("feistel-v2")
    for n in ENTROPY_LENGTHS:
        for j, e in enumerate((bytes(n), b"\xff" * n, *(_take(g, n) for _ in range(4)))):
            key = _take(g, KEY_LEN)
            m = mask_entropy(e, key, V2)
            assert unmask_entropy(m, key, V2) == e and m != e
            rows_f2.append((f"n{n}-{j}", key, e, m, check_code(m, key, V2)))
    # The self-test's known answer: its key, then v2's network and check code over its words.
    e = words_to_entropy(SELFTEST_WORDS)
    m = mask_entropy(e, selftest_key, V2)
    rows_f2.append(("selftest", selftest_key, e, m, check_code(m, selftest_key, V2)))
    assert entropy_to_words(m) == SELFTEST_MASKED and check_code(m, selftest_key) == SELFTEST_CHECK, \
        "update SELFTEST_MASKED and SELFTEST_CHECK (here and in Seedcoy.kt) from feistel-v2-vectors.tsv's selftest row"

    # NFKD over the keyboard's non-ASCII characters: the app's self-test checks the phone's against this.
    nfkd = unicodedata.normalize("NFKD", NFKD_CHECK_TEXT).encode()
    rows_n = [("keyboard", NFKD_CHECK_TEXT, nfkd, hashlib.sha256(nfkd).digest())]
    assert rows_n[0][3].hex() == NFKD_CHECK_SHA256, \
        "update NFKD_CHECK_SHA256 (here and in Seedcoy.kt) from nfkd-vectors.tsv's keyboard row"

    # Every word list: entropy to words and back (the same BIP39 code, another list).
    rows_l = []
    g = _stream("lists")
    for language in LANGUAGES:
        for j, n in enumerate(ENTROPY_LENGTHS + (16, 32)):
            e = bytes(n) if j == 5 else b"\xff" * n if j == 6 else _take(g, n)
            words = entropy_to_words(e, language)
            assert words_to_entropy(words, language) == e
            assert words_to_entropy([_typed(w) for w in words], language) == e  # typed without accents
            rows_l.append((f"{language}-{j}", language, e, " ".join(words)))

    # End to end, with the v2 Argon2id (256 MiB): few passwords, since each is a second or more in the tests.
    rows_v2 = []
    g = _stream("v2")
    for name, language, password, words in V2_ROWS:
        if words is None:
            n = ENTROPY_LENGTHS[next(g) % len(ENTROPY_LENGTHS)]
            words = " ".join(entropy_to_words(_take(g, n), language))
        key = derive_key(password, V2)
        m = mask_entropy(words_to_entropy(words.split(), language), key, V2)
        masked = entropy_to_words(m, language)
        assert unmask(masked, password, V2, language) == words.split()
        rows_v2.append((name, language, password, password_bytes(password), words, key, " ".join(masked),
                        check_code(m, key, V2)))
    by = {r[0]: r for r in rows_v2}
    assert by["nfkd-composed"][5] == by["nfkd-decomposed"][5], "NFKD: composed and decomposed must give the same key"
    assert by["words-capitals"][5] == by["words"][5], "a word password: capitals and spaces don't count"
    assert by["words-fullwidth"][3] == b"angry crater", "NFKD first, then the word form"
    assert len({by[n][5] for n in ("words", "words-one", "words-digit", "words-accent")}) == 4

    def tsv(path, header, rows):
        with open(os.path.join(vec, path), "w", encoding="utf-8", newline="\n") as f:
            f.write("# " + "\t".join(header) + "\n")
            for r in rows:
                f.write("\t".join(x.hex() if isinstance(x, bytes) else str(x) for x in r) + "\n")

    os.makedirs(vec, exist_ok=True)
    tsv("argon2-vectors.tsv", ("name", "password", "salt", "secret", "ad", "t", "m_kib", "p", "length", "tag"), rows_a)
    tsv("hash-vectors.tsv", ("name", "algorithm", "key", "data", "length", "digest"), rows_h)
    tsv("feistel-v2-vectors.tsv", ("name", "key", "entropy", "masked", "check_code"), rows_f2)
    tsv("wordlist-vectors.tsv", ("name", "language", "entropy", "words"), rows_l)
    tsv("nfkd-vectors.tsv", ("name", "text", "nfkd_utf8", "sha256"), rows_n)
    tsv("seedcoy-v2-vectors.tsv", ("name", "language", "password", "password_bytes", "words", "key",
                                   "masked_words", "check_code"), rows_v2)
    with open(os.path.join(root, KOTLIN_VECTORS), "w", encoding="ascii", newline="\n") as f:
        f.write(kotlin_vectors(root))


def read_tsv(root: str, name: str) -> "list[list[str]]":
    with open(os.path.join(root, "vectors", name), encoding="utf-8") as f:
        return [line.rstrip("\n").split("\t") for line in f if line.strip() and not line.startswith("#")]


KOTLIN_VECTORS = "core/src/commonTest/kotlin/rs/zivke/seedcoy/core/Vectors.kt"


def _kt(s: str) -> str:
    """A Kotlin string literal. Non-ASCII as \\u escapes, so the file is plain ASCII."""
    out = []
    for ch in s:
        if ch in '"\\$':
            out.append("\\" + ch)
        elif 32 <= ord(ch) < 127:
            out.append(ch)
        else:
            out.extend(f"\\u{u:04x}" for u in struct.unpack(f"<{len(ch.encode('utf-16-le')) // 2}H",
                                                            ch.encode("utf-16-le")))
    return '"' + "".join(out) + '"'


def kotlin_vectors(root: str) -> str:
    """The Kotlin test vectors, made from vectors/*.tsv (the tests check that the file is up to date)."""
    lines = [
        "// SPDX-License-Identifier: 0BSD",
        "// Copyright (C) 2026 zivke",
        "// Generated by `python3 tools/seedcoy.py vectors` from vectors/*.tsv. Do not edit.",
        "",
        "package rs.zivke.seedcoy.core",
        "",
        "internal class Argon2Vector(val name: String, val password: String, val salt: String, val secret: String,",
        "    val ad: String, val t: Int, val mKib: Int, val p: Int, val length: Int, val tag: String)",
        "internal class Bip39Vector(val entropy: String, val words: String)",
        "internal class HashVector(val name: String, val algorithm: String, val key: String, val data: String,",
        "    val length: Int, val digest: String)",
        "internal class FeistelV2Vector(val name: String, val key: String, val entropy: String, val masked: String,",
        "    val checkCode: String)",
        "internal class WordlistVector(val name: String, val language: String, val entropy: String, val words: String)",
        "internal class NfkdVector(val name: String, val text: String, val nfkdUtf8: String, val sha256: String)",
        "internal class V2Vector(val name: String, val language: String, val password: String,",
        "    val passwordBytes: String, val words: String, val key: String, val maskedWords: String,",
        "    val checkCode: String)",
        "",
        "internal object Vectors {",
        "    val argon2 = listOf(",
    ]
    for r in read_tsv(root, "argon2-vectors.tsv"):
        lines.append(f"        Argon2Vector({', '.join(_kt(x) for x in r[:5])}, {r[5]}, {int(r[6])}, {int(r[7])}, "
                     f"{int(r[8])}, {_kt(r[9])}),")
    lines += ["    )", "    val hashes = listOf("]
    for r in read_tsv(root, "hash-vectors.tsv"):
        lines.append(f"        HashVector({', '.join(_kt(x) for x in r[:4])}, {int(r[4])}, {_kt(r[5])}),")
    lines += ["    )", "    val bip39 = listOf("]
    for e, w in read_tsv(root, "bip39-vectors.tsv"):
        lines.append(f"        Bip39Vector({_kt(e)}, {_kt(w)}),")
    lines += ["    )", "    val feistelV2 = listOf("]
    for r in read_tsv(root, "feistel-v2-vectors.tsv"):
        lines.append(f"        FeistelV2Vector({', '.join(_kt(x) for x in r)}),")
    lines += ["    )", "    val wordlists = listOf("]
    for r in read_tsv(root, "wordlist-vectors.tsv"):
        lines.append(f"        WordlistVector(\n            " + ",\n            ".join(_kt(x) for x in r) + ",\n        ),")
    lines += ["    )", "    val nfkd = listOf("]
    for r in read_tsv(root, "nfkd-vectors.tsv"):
        lines.append(f"        NfkdVector(\n            " + ",\n            ".join(_kt(x) for x in r) + ",\n        ),")
    lines += ["    )", "    val v2 = listOf("]
    for r in read_tsv(root, "seedcoy-v2-vectors.tsv"):
        lines.append(f"        V2Vector(\n            " + ",\n            ".join(_kt(x) for x in r) + ",\n        ),")
    lines += ["    )", "}", ""]
    return "\n".join(lines)


# ------------------------------------------------------ built-in Argon2id ---
#
# Last resort, for a machine where neither package can be installed: Argon2id (RFC 9106, one lane,
# no secret or associated data) in plain Python, from SeedTag's seedtag.py. Slow (about four minutes per
# password tried, and 300 MB of memory) and not constant-time, which is no concern for your own
# phrase on an offline machine. Checked against the same vectors as the packages.

_M32, _M64 = 0xFFFFFFFF, 0xFFFFFFFFFFFFFFFF
_BLOCK = struct.Struct("<128Q")  # an Argon2 block: 1024 bytes, 128 little-endian 64-bit words


def _blake2b_long(data: bytes, length: int) -> bytes:
    """H' (RFC 9106 section 3.3): a hash of any length, built from BLAKE2b."""
    data = struct.pack("<I", length) + data
    if length <= 64:
        return hashlib.blake2b(data, digest_size=length).digest()
    r = (length + 31) // 32 - 2
    v = hashlib.blake2b(data, digest_size=64).digest()
    out = [v[:32]]
    for _ in range(r - 1):
        v = hashlib.blake2b(v, digest_size=64).digest()
        out.append(v[:32])
    out.append(hashlib.blake2b(v, digest_size=length - 32 * r).digest())
    return b"".join(out)


def _gb_indexes():
    """The (a, b, c, d) word indexes of GB, in order, for the 8 row and then 8 column permutations
    of the compression function G (RFC 9106 section 3.5), over a block as 128 words."""
    rows = [[16 * i + k for k in range(16)] for i in range(8)]
    cols = [[2 * i + 16 * k + h for k in range(8) for h in (0, 1)] for i in range(8)]
    out = []
    for v in rows + cols:
        out += [(v[0], v[4], v[8], v[12]), (v[1], v[5], v[9], v[13]),
                (v[2], v[6], v[10], v[14]), (v[3], v[7], v[11], v[15]),
                (v[0], v[5], v[10], v[15]), (v[1], v[6], v[11], v[12]),
                (v[2], v[7], v[8], v[13]), (v[3], v[4], v[9], v[14])]
    return out


_GB = _gb_indexes()


def _compress(x: int, y: int) -> int:
    """G(X, Y) on two blocks, each held as one 8192-bit little-endian int."""
    r = x ^ y
    v = list(_BLOCK.unpack(r.to_bytes(1024, "little")))
    for a, b, c, d in _GB:
        va, vb, vc, vd = v[a], v[b], v[c], v[d]
        va = (va + vb + 2 * (va & _M32) * (vb & _M32)) & _M64
        vd ^= va
        vd = (vd >> 32) | ((vd << 32) & _M64)
        vc = (vc + vd + 2 * (vc & _M32) * (vd & _M32)) & _M64
        vb ^= vc
        vb = (vb >> 24) | ((vb << 40) & _M64)
        va = (va + vb + 2 * (va & _M32) * (vb & _M32)) & _M64
        vd ^= va
        vd = (vd >> 16) | ((vd << 48) & _M64)
        vc = (vc + vd + 2 * (vc & _M32) * (vd & _M32)) & _M64
        vb ^= vc
        vb = (vb >> 63) | ((vb << 1) & _M64)
        v[a], v[b], v[c], v[d] = va, vb, vc, vd
    return int.from_bytes(_BLOCK.pack(*v), "little") ^ r


def argon2id_builtin(pw: bytes, salt: bytes, t: int, m_kib: int, length: int) -> bytes:
    """Argon2id v1.3 with parallelism 1, t passes over m_kib KiB, a length-byte tag."""
    p, kind, version = 1, 2, 0x13
    h0 = hashlib.blake2b(
        struct.pack("<6I", p, length, m_kib, t, version, kind)
        + struct.pack("<I", len(pw)) + pw + struct.pack("<I", len(salt)) + salt
        + struct.pack("<II", 0, 0),  # no secret, no associated data
        digest_size=64).digest()
    q = 4 * (m_kib // 4)  # blocks in the one lane
    if q < 8:
        raise ValueError("Argon2id needs at least 8 KiB")
    seg = q // 4
    mem = [0] * q
    for i in (0, 1):
        mem[i] = int.from_bytes(_blake2b_long(h0 + struct.pack("<II", i, 0), 1024), "little")
    for r in range(t):
        for s in range(4):
            independent = r == 0 and s < 2  # Argon2id: data-independent addressing here (3.4.1.2)
            counter = 0
            addresses = ()
            for k in range(2 if r == 0 and s == 0 else 0, seg):
                j = s * seg + k
                prev = mem[j - 1]  # j - 1 is -1 only for j == 0: the last block, as it should be
                if independent:
                    if k % 128 == 0 or not addresses:
                        counter += 1
                        z = int.from_bytes(struct.pack("<7Q", r, 0, s, q, t, kind, counter), "little")
                        addresses = _BLOCK.unpack(_compress(0, _compress(0, z)).to_bytes(1024, "little"))
                    j1 = addresses[k % 128] & _M32
                else:
                    j1 = prev & _M32
                # Which earlier block to mix in (3.4.2), the lane always being this one.
                if r == 0:
                    area, origin = j - 1, 0
                else:
                    area, origin = q - seg + k - 1, (s + 1) * seg % q
                x = (j1 * j1) >> 32
                ref = mem[(origin + area - 1 - ((area * x) >> 32)) % q]
                new = _compress(prev, ref)
                mem[j] = new if r == 0 else mem[j] ^ new
    return _blake2b_long(mem[q - 1].to_bytes(1024, "little"), length)


# ------------------------------------------------------------- apk-cert ----

# The app's certificate, checked with the standard library alone (from SeedTag), so that an heir needs neither the
# Android SDK nor a JDK. The same digest as tools/release-cert.sha256, which tools/sign-release.sh signs with
# (test_seedcoy checks they agree). Empty until the first signed release: apk-cert then can't say "genuine".
RELEASE_CERT_SHA256 = ""

# APK Signature Scheme blocks (source.android.com, "APK Signature Scheme v2" and "v3"). Android 9 and later use the
# newest scheme the APK has, Android 8 uses v2; Seedcoy needs Android 8, so the old JAR signature (v1) never counts.
_APK_SCHEMES = {0x7109871A: "v2", 0xF05368C0: "v3", 0x1B93AD61: "v3.1"}


class ApkError(ValueError):
    pass


def _lp(buf: bytes, pos: int) -> "tuple[bytes, int]":
    """A length-prefixed (uint32, little-endian) field at [pos], and the position after it."""
    if pos + 4 > len(buf):
        raise ApkError("the APK's signature block is damaged")
    end = pos + 4 + int.from_bytes(buf[pos:pos + 4], "little")
    if end > len(buf):
        raise ApkError("the APK's signature block is damaged")
    return buf[pos + 4:end], end


def _lp_items(buf: bytes) -> "list[bytes]":
    items, pos = [], 0
    while pos < len(buf):
        item, pos = _lp(buf, pos)
        items.append(item)
    return items


def apk_signers(data: bytes) -> "dict[str, list[str]]":
    """For each signature scheme block in an APK, the SHA-256 of each signer's certificate (hex). Reads only:
    the signatures themselves are Android's to check, at install. So this must read the same block Android does: a
    file that could be read in two ways (a scheme twice, a ZIP comment that could hold another end record) is refused,
    since it could show the genuine certificate here and install with another."""
    eocd = data.rfind(b"PK\x05\x06", max(0, len(data) - 65557))
    if eocd < 0 or eocd + 22 > len(data):
        raise ApkError("this isn't an APK (not a ZIP file)")
    if eocd + 22 != len(data) or data[eocd + 20:] != b"\0\0":
        raise ApkError("the APK has something after its end, which no Seedcoy release has")
    cd = int.from_bytes(data[eocd + 16:eocd + 20], "little")
    if cd + int.from_bytes(data[eocd + 12:eocd + 16], "little") != eocd:
        raise ApkError("the APK's ZIP directory is damaged")
    if cd < 32 or cd > eocd or data[cd - 16:cd] != b"APK Sig Block 42":
        raise ApkError("this APK has no signature of scheme v2 or later, which every Seedcoy release has")
    size = int.from_bytes(data[cd - 24:cd - 16], "little")
    start = cd - size - 8
    if size < 24 or start < 0 or int.from_bytes(data[start:start + 8], "little") != size:
        raise ApkError("the APK's signature block is damaged")
    pairs, pos, found = data[start + 8:cd - 24], 0, {}
    while pos < len(pairs):
        if pos + 12 > len(pairs):
            raise ApkError("the APK's signature block is damaged")
        n = int.from_bytes(pairs[pos:pos + 8], "little")
        if n < 4 or pos + 8 + n > len(pairs):
            raise ApkError("the APK's signature block is damaged")
        scheme = _APK_SCHEMES.get(int.from_bytes(pairs[pos + 8:pos + 12], "little"))
        if scheme in found:
            raise ApkError(f"the APK has two {scheme} signature blocks, which no Seedcoy release has")
        if scheme:
            signers, _ = _lp(pairs[pos + 12:pos + 8 + n], 0)
            digests = []
            for signer in _lp_items(signers):
                signed_data, _ = _lp(signer, 0)
                _, p = _lp(signed_data, 0)  # the digests
                certs, _ = _lp(signed_data, p)
                first = _lp_items(certs)[:1]
                if not first:
                    raise ApkError("the APK's signature block is damaged")
                digests.append(hashlib.sha256(first[0]).hexdigest())
            found[scheme] = digests
        pos += 8 + n
    if not found:
        raise ApkError("this APK has no signature of scheme v2 or later, which every Seedcoy release has")
    return found


def _apk_cert(argv: "list[str]") -> int:
    if len(argv) != 1 or not os.path.isfile(argv[0]):
        print("apk-cert needs the app file: python3 -I -S seedcoy.py apk-cert seedcoy.apk", file=sys.stderr)
        return 2
    with open(argv[0], "rb") as fh:
        data = fh.read()
    print(f"file SHA-256:        {hashlib.sha256(data).hexdigest()}")
    try:
        found = apk_signers(data)
    except ApkError as e:
        print(f"FAIL: {e}. Don't install it.", file=sys.stderr)
        return 1
    certs = sorted({d for digests in found.values() for d in digests})
    for d in certs:
        print(f"certificate SHA-256: {d}  ({', '.join(s for s in found if d in found[s])})")
    if any(len(digests) != 1 for digests in found.values()):
        print("NOT GENUINE: signed by more than one key; Seedcoy releases have one. Don't install it.")
        return 1
    if not RELEASE_CERT_SHA256:
        print("UNKNOWN: this copy of seedcoy.py has no release certificate to compare with (it's from before the first "
              "signed release). Compare the certificate above with the one the release page and README publish.")
        return 3
    if certs != [RELEASE_CERT_SHA256]:
        print("NOT GENUINE: this isn't Seedcoy's release certificate. Don't install it.")
        return 1
    print("OK: it carries Seedcoy's release certificate. This doesn't check the signature: Android does, when it installs "
          "the app. The file's SHA-256 above is the stronger check, if you have it on paper or from the release page: "
          "all 64 characters must be the same.")
    return 0


# ------------------------------------------------------------------ CLI ----

def _read_words(prompt: str) -> "tuple[list[str], list[str]]":
    """
    The words and the lists they're a phrase in (almost always one). Fails early, before the slow key derivation,
    naming a position, never a word.
    """
    words = normalize_words(getpass.getpass(prompt))
    if len(words) not in WORD_COUNTS:
        raise ValueError(f"expected 12/15/18/21/24 words, got {len(words)}")
    found = languages_of(words)
    if not found:
        # The list most of the words are in names the first word it lacks.
        best = max(LANGUAGES, key=lambda name: sum(_typed(w) in _INDEXES[name] for w in words))
        words_to_entropy(words, best)
    # The words are in each of these lists; the checksum almost always fits only one of them.
    fits = []
    for name in found:
        try:
            words_to_entropy(words, name)
            fits.append(name)
        except ValueError:
            pass
    if not fits:
        words_to_entropy(words, found[0])  # raises: the checksum
    return words, fits


def _choose_list(fits: "list[str]") -> str:
    """The one list, or the one the user names when the words are a phrase in several."""
    if len(fits) == 1:
        return fits[0]
    answer = input(f"These words are a phrase in several lists ({', '.join(fits)}). Which one? ").strip().lower()
    if answer not in fits:
        raise ValueError(f"expected one of: {', '.join(fits)}")
    return answer


def _print_words(title: str, words: "list[str]") -> None:
    print(title)
    for i in range(0, len(words), 4):
        print("  " + "  ".join(f"{i + k + 1:>2}. {w:<9}" for k, w in enumerate(words[i:i + 4])).rstrip())


def _again(ask):
    """
    ask(), and again after each slip (a word off the list, a code with a wrong character), so that a typo in one answer
    doesn't cost the others: 24 hidden words, or the minutes a slow computer needs. Ctrl+C stops.
    """
    problem = None
    while True:
        try:
            return ask()
        except UnicodeError:
            raise
        except ValueError as e:
            problem = e
            print(f"error: {e}\nType it again, or press Ctrl+C to stop.", file=sys.stderr)
        except EOFError:  # not a terminal: nobody to ask
            if problem is None:
                raise
            raise SystemExit(1) from None


def main(argv: "list[str]") -> int:
    global builtin_only
    args = [a for a in argv if a != "--builtin"]
    builtin_only = len(args) != len(argv)
    cmd = args[0] if args else ""
    if cmd == "apk-cert":
        if builtin_only:
            print("apk-cert needs no Argon2id: leave out --builtin.", file=sys.stderr)
            return 64
        return _apk_cert(args[1:])
    try:
        if cmd == "mask" and len(args) == 1:
            fmt = CURRENT
            words, fits = _again(lambda: _read_words("Real seed phrase (hidden): "))
            language = _again(lambda: _choose_list(fits))
            password = getpass.getpass("Password (hidden): ")
            nfkd = unicodedata.normalize("NFKD", password)
            word_password = word_form(nfkd) is not None
            if invisible_in(password):
                print("The password has a character that can't be seen on paper, such as a tab or a zero-width space "
                      "(pasted text can hold them). Type it by hand. Nothing was masked.", file=sys.stderr)
                return 1
            # As the app: stray spaces can't be seen on paper, so only a word password (which ignores them) may have them.
            if not word_password and (nfkd != nfkd.strip(" ") or "  " in nfkd):
                print("The password starts or ends with a space, or has two spaces in a row. On paper they can't be "
                      "seen, and it must be typed exactly: remove them. Nothing was masked.", file=sys.stderr)
                return 1
            # Compared as the key reads them: a word password's capitals and spacing don't count.
            if password_bytes(password) != password_bytes(getpass.getpass("Password again, from your written copy: ")):
                print("The passwords differ. Nothing was masked.", file=sys.stderr)
                return 1
            if word_password:
                print("This password is words only: it's read in lower case with one space between the words, so "
                      "capitals and extra spaces won't matter when you unmask.", file=sys.stderr)
            if not app_can_type(password):
                print("The Seedcoy app can't type this password (a character its keyboard doesn't have, or more than "
                      f"{APP_MAX_PASSWORD} characters): only seedcoy.py will unmask these words.", file=sys.stderr)
            print("Only random words (8 made with coins or dice: about 88 bits) are safe from guessing; quotes, lyrics, "
                  "sayings and names are tried first, against every masked phrase at once.", file=sys.stderr)
            if not self_test():  # as the app, before its first mask
                print("Self-test failed: this computer's Argon2id or Unicode gives a wrong answer, so only it could "
                      "unmask the result. Nothing was masked.", file=sys.stderr)
                return 2
            key = derive_key(password, fmt)
            e = words_to_entropy(words, language)
            m = mask_entropy(e, key, fmt)
            if unmask_entropy(m, key, fmt) != e:  # never expected: a broken backend
                print("Self-check failed: the masked phrase doesn't unmask. Don't use it.", file=sys.stderr)
                return 2
            masked = entropy_to_words(m, language)
            _print_words(f"Masked phrase (Seedcoy {fmt.name}, {language.capitalize()}, {len(masked)} words):", masked)
            print(f"Check code: {check_code(m, key, fmt)}")
            print("Write the words down with no label: they're a valid seed phrase of a different, empty wallet. "
                  f"The version ({fmt.name}) and the check code go on the password's copies, never next to these "
                  "words: next to them, the check code would let whoever finds them test passwords faster.",
                  file=sys.stderr)
            return 0
        if cmd == "unmask" and len(args) == 1:
            fmt = CURRENT
            def ask_words():
                return _read_words("Masked seed phrase (hidden): ")

            def ask_code():
                typed = input("Check code on your password's copy (Enter if you have none): ").strip()
                return read_check_code(typed) if typed else None

            words, fits = _again(ask_words)
            code = _again(ask_code)
            # Without a code, a phrase valid in several lists needs the user's choice; with one, the code picks it.
            language = _again(lambda: _choose_list(fits)) if code is None else None
            password = getpass.getpass("Password (hidden): ")
            key = derive_key(password, fmt)
            while code is not None:
                matching = [name for name in fits if check_code(words_to_entropy(words, name), key, fmt) == code]
                if matching:
                    language = _again(lambda: _choose_list(matching))
                    break
                print("The check code doesn't match: the password, a word or the check code itself is wrong. "
                      "Nothing is shown. If all three match your copies, the code itself may have been written "
                      "down wrong: type c, press Enter at the check code, and check the result in the wallet.",
                      file=sys.stderr)
                try:
                    what = input("Type again: p = the password, w = the words, c = the check code, Enter = stop: ")
                except EOFError:
                    return 1
                what = what.strip().lower()
                if what == "":
                    return 1
                if what == "w":
                    words, fits = _again(ask_words)
                elif what == "c":  # no key derivation again: it doesn't depend on the code, nor on the words
                    code = _again(ask_code)
                    if code is None:
                        language = _again(lambda: _choose_list(fits))
                elif what == "p":
                    password = getpass.getpass("Password (hidden): ")
                    key = derive_key(password, fmt)
            m = words_to_entropy(words, language)
            _print_words(f"Unmasked phrase (Seedcoy {fmt.name}, {language.capitalize()}, {len(words)} words):",
                         entropy_to_words(unmask_entropy(m, key, fmt), language))
            if code is not None:
                print("The check code matches: the password and the masked words are the ones it was made with.",
                      file=sys.stderr)
            else:
                print("Every password gives a valid phrase: check that this is your wallet before relying on it.",
                      file=sys.stderr)
            return 0
        if cmd == "selftest" and len(args) == 1:
            ok = self_test()
            print(f"Argon2id from {kdf_used}: " + ("known answer OK" if ok else "WRONG ANSWER, don't use it"))
            return 0 if ok else 2
        if cmd == "vectors" and len(args) == 1:
            write_vectors(os.getcwd())
            print("wrote vectors/*.tsv and " + KOTLIN_VECTORS)
            return 0
    except UnicodeError:  # before ValueError, which it is: its message shows a byte or character of the input
        print("error: this terminal's text encoding doesn't fit what was typed or printed. Use a UTF-8 terminal, or "
              "run it as: python3 -I -X utf8 seedcoy.py " + cmd, file=sys.stderr)
        return 1
    except (ValueError, NoArgon2) as e:
        print(f"error: {e}", file=sys.stderr)
        return 1
    except (KeyboardInterrupt, EOFError):
        print(file=sys.stderr)
        return 130
    print(__doc__.split("\n\n")[1], file=sys.stderr)
    print("usage: seedcoy.py [--builtin] mask | unmask | selftest | vectors   or   seedcoy.py apk-cert APK",
          file=sys.stderr)
    return 64


# The oldest Python this file is tested on (CI, .github/workflows/test.yml): a Mac's Command Line Tools have 3.9.
MIN_PYTHON = (3, 9)

if __name__ == "__main__":
    if sys.version_info < MIN_PYTHON:
        print(f"seedcoy.py needs Python {MIN_PYTHON[0]}.{MIN_PYTHON[1]} or newer; this is "
              f"{sys.version_info[0]}.{sys.version_info[1]}. Install a newer one from python.org.", file=sys.stderr)
        sys.exit(64)
    sys.exit(main(sys.argv[1:]))
