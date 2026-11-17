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