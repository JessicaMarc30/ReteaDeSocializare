LABORATOR 5 MAP

Aplicatia face aceleasi operatii ca la laboratorul 4. S-a schimbat locul unde
stau datele: o baza de date PostgreSQL, iar id-ul utilizatorilor este generat
de stocare, nu de service.

1. BAZA DE DATE

Baza se numeste socialnetwork si are doua tabele, create cu scriptul
sql/socialnetwork.sql:

 users(id, first_name, last_name)
   id este BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, deci valoarea
   este generata de baza la fiecare inserare.

 friendships(id1, id2, friends_from)
   cheia primara este perechea (id1, id2), cu CHECK (id1 < id2), deci o
   prietenie este stocata o singura data, cu id-ul mai mic pe prima pozitie.
   Clasa Friendship ordoneaza deja id-urile in constructor, deci cele doua
   reguli se potrivesc.

Decizie: stergerea prieteniilor unui utilizator sters se face prin
ON DELETE CASCADE, nu prin stergere explicita in service.
Motivul: regula tine de integritatea datelor, iar baza o respecta indiferent
cine scrie in ea (aplicatia, pgAdmin sau un alt program). Daca stergerea ar fi
facuta doar in service, o stergere din pgAdmin ar lasa prietenii orfane.
In plus, se executa o singura comanda, nu una pentru fiecare prietenie.

2. REPOSITORY-URILE PENTRU BAZA DE DATE

UserDbRepository si FriendshipDbRepository implementeaza aceeasi interfata
Repository<ID, E> ca repository-urile din memorie si din fisier, deci restul
aplicatiei (service, UI) nu se modifica deloc.

- conexiunea se obtine cu DriverManager.getConnection(url, user, password),
  cu parametrii primiti de la factory din config.properties
- Connection, PreparedStatement si ResultSet se deschid in try-with-resources,
  deci se inchid automat, chiar si cand apare o exceptie
- toate interogarile folosesc PreparedStatement cu ?, iar valorile se pun cu
  setInt, setString sau setTimestamp; nicio valoare nu este concatenata in
  textul SQL
- nu se pastreaza nimic in memorie: fiecare operatie este o interogare

Id-ul generat pentru User
In INSERT nu se trimite coloana id. Statement-ul este pregatit cu
RETURN_GENERATED_KEYS, iar dupa executeUpdate() id-ul este citit din
getGeneratedKeys() si pus pe entitate cu setID. Consola afiseaza astfel id-ul
primit de la baza de date.

Contractul Repository este respectat:
- argument null -> IllegalArgumentException
- validarea se face inainte de save si inainte de update
- update pentru un id inexistent intoarce entitatea, pentru ca executeUpdate()
  intoarce 0 randuri modificate
- delete intoarce entitatea stearsa (citita cu findOne inainte de stergere)
  sau null daca nu exista

Limitare asumata: id-ul prieteniei
Tabela friendships nu are coloana id, pentru ca o prietenie este identificata
de perechea (id1, id2). Interfata Repository cere insa un id intreg, asa ca
id-ul unei prietenii este pozitia ei in lista ordonata dupa (id1, id2),
calculata de baza la citire cu ROW_NUMBER(). Id-ul nu este stocat, deci se
poate schimba dupa stergerea altei prietenii. Din acest motiv UserService.
removeUser sterge prieteniile in ordine descrescatoare dupa id: o stergere nu
muta pozitiile mai mici decat ea.

3. FACTORY SI CONFIGURARE

Trecerea intre MEMORY, FILE si DATABASE se face doar din config.properties,
prin repository.type. RepositoryFactory foloseste acelasi EnumMap de
Supplier-e ca la laboratorul 4; doar reteta tipului configurat se executa.
Tot in config.properties stau db.url, db.user si db.password.

config.properties contine parola reala si este trecut in .gitignore. In
proiect se afla config.example.properties, cu aceleasi chei si fara parola:
cine cloneaza proiectul il copiaza sub numele config.properties si isi pune
datele lui.

Proiectul este un proiect IntelliJ, nu Gradle, deci driverul PostgreSQL
42.7.7 este adaugat ca biblioteca: fisierul lib/postgresql-42.7.7.jar, pus in
Project Structure -> Libraries.

4. TRATAREA EXCEPTIILOR

SQLException este o exceptie verificata si nu apare in semnatura metodelor din
Repository, pentru ca interfata nu trebuie sa stie ca exista baze de date.
Fiecare metoda o prinde si o impacheteaza intr-o RepositoryException, la fel
cum la laboratorul 4 se impacheta IOException.

Traducerea se face in clasa SqlErrors, pe baza codului SQLState primit de la
PostgreSQL:
 08xxx -> baza de date oprita sau url gresit
 28P01 -> utilizator sau parola gresita
 3D000 -> baza de date inexistenta
 42P01 -> tabela lipsa
 23503 -> cheie straina incalcata (utilizator inexistent)
 23505 -> cheie primara incalcata (prietenia exista deja)
 23514 -> CHECK incalcat (id1 < id2)
Utilizatorul vede in meniu un mesaj scurt si clar, fara stack trace.
Exceptia originala este pastrata drept cauza, deci informatia nu se pierde.
Nu exista catch gol si nu exista catch (Exception e).

5. SQL INJECTION

Un nume de forma '); DROP TABLE users; -- este salvat ca text obisnuit,
pentru ca PreparedStatement trimite comanda si valorile separat: valoarea nu
este niciodata interpretata ca SQL. Validatorul aplicatiei accepta doar
litere, deci acest nume nu trece de validare in rulare normala.

6. VERSIONARE

Lucrul este impartit in commit-uri mici: driverul JDBC, SqlErrors,
UserDbRepository, FriendshipDbRepository, scriptul SQL, configurarea si
readme-ul.




LABORATOR 6 MAP

Aplicatia face aceleasi operatii ca la laboratorul 5. S-a schimbat felul in
care se citesc listele: utilizatorii si prietenii unui utilizator se afiseaza
pe pagini, iar paginarea se face in SQL, nu in Java. Se cere doar pentru
repository.type=DATABASE; pentru MEMORY si FILE listele se afiseaza intregi,
ca inainte.

1. CLASELE DE PAGINARE

In pachetul util.paging sunt doua record-uri, dupa modelul Page si PageRequest
din proiectul de seminar:

 Pageable(pageNumber, pageSize)
   Specificatia unei pagini: care pagina si cate elemente are. Nu contine
   elemente. offset() = pageNumber * pageSize, valoarea pentru OFFSET.

 Page<E>(elementsOnPage, totalNumberOfElements)
   Continutul unei pagini si numarul total de elemente din lista intreaga.
   totalPages(pageSize) imparte cu rotunjire in sus.

Decizie: paginile se numeroteaza de la 0.
Motivul: enuntul cere eroare pentru pageNumber < 0, nu si pentru 0, deci 0
este o pagina valida. Pe ecran se afiseaza de la 1.

Decizie: validarea sta in constructorul lui Pageable.
Motivul: un Pageable invalid nu poate exista, deci nicio metoda care il
primeste nu mai verifica nimic. Regula traieste intr-un singur loc.

Decizie: elementsOnPage este Collection<E>, nu List<E>.
Motivul: o pagina este parcursa, nu accesata dupa index, deci se cere cel mai
slab tip care acopera nevoia.

De ce Page tine si totalul: lista de pe pagina nu spune nimic despre ce a
ramas in afara ei. Din total se calculeaza "Page x of y" si se afla daca mai
exista o pagina urmatoare.

2. REPOSITORY-URILE

PagingRepository<ID, E> extinde Repository si adauga findAllOnPage(Pageable).
FriendsPagingRepository adauga findFriendsOnPage(Integer, Pageable).

Decizie: interfete separate, nu metode in Repository.
Motivul: repository-urile din memorie si din fisier nu pot pagina in SQL si ar
fi fost obligate sa implementeze metode pe care nu le pot respecta. A doua
metoda nici nu incape in PagingRepository: are un parametru in plus si
intoarce Page<User> dintr-un repository de prietenii.

UserDbRepository.findAllOnPage
  SELECT id, first_name, last_name FROM users ORDER BY id LIMIT ? OFFSET ?
  ORDER BY id este obligatoriu: fara el ordinea nu este garantata, iar doua
  pagini consecutive s-ar putea suprapune sau ar putea sari un utilizator.

FriendshipDbRepository.findFriendsOnPage
  SELECT u.id, u.first_name, u.last_name
  FROM friendships f
  JOIN users u ON u.id = CASE WHEN f.id1 = ? THEN f.id2 ELSE f.id1 END
  WHERE f.id1 = ? OR f.id2 = ?
  ORDER BY u.id LIMIT ? OFFSET ?

  Tabela are CHECK (id1 < id2), deci un utilizator apare uneori pe id1 si
  alteori pe id2, iar prietenul lui este celalalt capat al randului. CASE
  calculeaza acel capat si este folosit drept conditie de JOIN, ca sa se aduca
  direct numele din users. Interogarea are cinci parametri: trei primesc
  acelasi userId, ultimii doi sunt pageSize si offset.

Decizie: paginarea se face in SQL, nu in Java.
Motivul: baza trimite doar randurile paginii. Masurat pe 5000 de utilizatori,
findAll() produce un Seq Scan peste toata tabela, iar varianta cu LIMIT un
Index Scan care se opreste dupa primele cinci randuri.

Decizie: totalul vine dintr-un COUNT(*) separat, pe aceeasi conexiune.
Motivul: deschiderea unei conexiuni este operatia cea mai scumpa, deci metoda
privata count primeste Connection ca parametru. COUNT(*) OVER () ar fi dat
pagina si totalul intr-o interogare, dar la o pagina de dupa ultima nu se
intoarce niciun rand, deci totalul s-ar fi pierdut exact cand e nevoie de el.

3. SERVICE SI CONFIGURARE

UserService primeste in constructor Repository, nu PagingRepository, pentru ca
factory-ul poate crea si repository-uri din memorie sau din fisier. Metodele de
paginare verifica tipul cu instanceof si arunca UnsupportedOperationException
daca repository-ul nu stie sa pagineze. isPagingSupported() spune UI-ului daca
poate folosi pagini.

getFriendsOnPage apeleaza findExisting inainte de interogare: un id inexistent
da EntityNotFoundException, nu o pagina goala care ar fi aratat la fel ca un
utilizator fara prieteni.

Marimea paginii este cheia page.size din config.properties, citita de
RepositoryFactory.getPageSize() si transmisa consolei din Main.

Decizie: citirea lui page.size sta in factory.
Motivul: factory-ul este singura clasa care deschide config.properties. Mai
curat ar fi fost o clasa separata de configurare, dar pentru o cheie in plus nu
merita. Valorile invalide (lipsa, 0 sau text) dau RepositoryException la
pornire.

4. INTERFATA

Optiunea 6 afiseaza utilizatorii pe pagini, optiunea 7 cere un utilizator si
afiseaza prietenii lui pe pagini. Ambele folosesc metoda privata browsePages,
care primeste o functie ce stie sa obtina pagina cu numarul dat, deci exista o
singura implementare a navigarii. UI-ul nu contine SQL.

Fiecare pagina afiseaza "Page x of y", cu comenzile n, p si 0. La capete se
afiseaza un mesaj in loc sa se iasa din lista.

Decizie: pagina este ceruta din nou la fiecare pas.
Motivul: asa numarul de pagini este actualizat dupa adaugari si stergeri. Daca
pagina curenta nu mai exista, navigarea se muta pe ultima pagina existenta in
loc sa afiseze o pagina goala.

5. TESTARE

Datele de demonstratie sunt in sql/test_data.sql: 16 utilizatori si 12
prietenii. Cu page.size=5 rezulta 4 pagini de utilizatori.

Verificat manual:
- navigare inainte si inapoi, cu mesaje la prima si la ultima pagina
- pagini pline si pagina partiala de la final
- numarul de pagini actualizat dupa adaugarea si stergerea unui utilizator
- un utilizator cu 7 prieteni, afisati pe doua pagini
- un utilizator care apare si pe id1, si pe id2, cu toti prietenii gasiti
- un utilizator fara prieteni
- id inexistent si id care nu este numar
- page.size schimbat, 0 si text, cu mesaj de eroare la pornire
- repository.type=FILE, unde listele se afiseaza intregi, fara eroare

Denumiri: enuntul foloseste Utilizator, UtilizatorDbRepository si
PrietenieDbRepository; proiectul pastreaza numele din laboratoarele
anterioare. Id-urile sunt Integer in tot proiectul, deci findFriendsOnPage
primeste Integer userId, nu Long.

6. VERSIONARE

Lucrul este impartit in commit-uri mici: clasele de paginare, interfetele,
paginarea utilizatorilor, paginarea prietenilor, metodele din service,
configurarea, navigarea din consola, datele de test si readme-ul.






LABORATOR 7 MAP

Aplicatia are acum o interfata grafica JavaFX, construita peste proiectul din
laboratorul 6. Operatiile cu utilizatori si prietenii se fac din ferestre, iar
prietenia nu se mai adauga direct: se trimite o cerere, iar prietenia apare
doar daca destinatarul o accepta.

1. PORNIRE SI CONFIGURARE

- Baza socialnetwork se creeaza cu sql/socialnetwork.sql, apoi cu
  sql/friend_requests.sql (tabela noua). sql/test_data.sql adauga datele de
  demonstratie, dar mai intai sterge utilizatorii si prieteniile existente.
- Se copiaza src/main/resources/config.example.properties in config.properties
  si se completeaza parola. Interfata are nevoie de repository.type=DATABASE,
  pentru ca cererile de prietenie exista doar in baza de date; cu MEMORY sau
  FILE apare un mesaj de eroare la pornire.
- Pornire: gradlew run (clasa gui.StartApplication).
- build.gradle foloseste org.openjfx.javafxplugin cu javafx.controls si
  javafx.fxml. module-info.java cere aceleasi module, plus java.sql si driverul
  PostgreSQL, deschide pachetul gui pentru javafx.fxml (campurile @FXML se
  completeaza prin reflectie) si il exporta catre javafx.graphics.

2. CERERILE DE PRIETENIE

Tabela friend_requests(id, from_id, to_id, status, date):
 - id este BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY
 - from_id si to_id sunt foreign key catre users, cu ON DELETE CASCADE, deci
   cererile unui utilizator sters dispar odata cu el
 - status accepta doar PENDING, APPROVED sau REJECTED (CHECK)
 - CHECK (from_id <> to_id): nimeni nu isi trimite cerere lui insusi

Clase noi: FriendRequest (id, from, to, status, date), enum
FriendRequestStatus, FriendRequestValidation si FriendRequestDbRepository, care
implementeaza Repository<Long, FriendRequest>. Repository-ul este creat de
RepositoryFactory, ca si celelalte.

3. SERVICE: REGULILE

FriendRequestService contine regulile; interfata doar cere si afiseaza.

Trimiterea unei cereri (sendRequest) este refuzata daca:
 - lipseste expeditorul sau destinatarul
 - expeditorul este si destinatar
 - unul dintre utilizatori nu exista
 - cei doi sunt deja prieteni
 - exista deja o cerere PENDING intre ei, in oricare sens

Raspunsul (approve si reject) este refuzat daca cererea nu exista, daca
raspunde altcineva decat destinatarul sau daca nu mai este PENDING, deci se
poate raspunde o singura data. La approve se salveaza intai prietenia, apoi
statusul devine APPROVED; la reject statusul devine REJECTED si nu se creeaza
nicio prietenie.

getReceivedRequests intoarce o lista de ReceivedRequest, un record cu cererea
si utilizatorul care a trimis-o, cele mai noi primele. Cererea tine doar
id-urile, iar tabelul vrea numele expeditorului. Utilizatorii se citesc o
singura data, nu cate unul pentru fiecare cerere.

4. OBSERVER

UserService, FriendshipService si FriendRequestService extind
Observable<EntityChangeEvent> si apeleaza notifyObservers dupa fiecare
modificare (evenimentul are tipul ADD, UPDATE sau DELETE). MainController
implementeaza Observer: se aboneaza la toate trei in setServices, iar metoda
update reincarca tabelele. Serviciile nu stiu nimic despre fereastra, deci
ea ramane actualizata indiferent de unde vine modificarea.

5. INTERFATA

- main-view.fxml descrie fereastra principala, iar MainController este
  controllerul ei: tabelul de utilizatori pe pagini (Page x of y), utilizatorul
  selectat este utilizatorul curent, pentru care se arata prietenii (pe pagini)
  si cererile primite, cu Accept si Reject.
- Paginarea din laboratorul 6 (Page, Pageable, findAllOnPage) este refolosita;
  numarul de randuri este page.size din config.properties.
- edit-user-view.fxml si EditUserController: o singura fereastra pentru Add si
  Update. Primeste utilizatorul selectat, sau null la adaugare. Daca datele
  sunt respinse, fereastra ramane deschisa.
- Delete cere confirmare. Update, Delete si Send sunt dezactivate cat timp nu
  este selectat un utilizator, respectiv un destinatar. Accept si Reject sunt
  active doar pentru o cerere PENDING.
- StartApplication creeaza repository-urile si service-urile prin factory si
  le da controllerului prin setter (setServices). Controllerele apeleaza doar
  service-uri.
- Erorile: ErrorHandling.run prinde ValidationException, RepositoryException,
  IllegalArgumentException, EntityNotFoundException, DuplicateEntityException
  si UnsupportedOperationException si le arata cu MessageAlert, doar mesajul,
  fara stack trace. Nu exista catch gol si nu exista catch(Exception e).

6. DEMONSTRATIE

Pe datele din sql/test_data.sql:
 - o cerere trimisa si acceptata: statusul devine APPROVED, iar prietenia apare
   in lista de prieteni a ambilor utilizatori
 - o cerere respinsa: statusul devine REJECTED, fara prietenie
 - o cerere duplicata (si una in sens invers) este refuzata cu mesaj
 - cerere catre sine sau catre un prieten: refuzata cu mesaj
 - raspuns a doua oara la aceeasi cerere: refuzat cu mesaj
 - statusurile se vad in pgAdmin, in tabela friend_requests

7. VERSIONARE

config.properties (cu parola) si folderul javadoc/ nu sunt versionate. Javadoc
este scris in engleza pentru clasele si metodele noi.
 
