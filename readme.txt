LABORATOR 4 MAP
Aplicatia face exact ce facea la laboratorul 3: aceleasi operatii din meniu,
acelasi format al fisierelor de date, aceleasi avertismente pentru liniile
corupte (cu numarul liniei). S-a schimbat doar modul in care este scris codul.

1 Interfete Functionale si expresii lambda
Interfata Validation<T> cu metoda default andThen
Interfata este adnotata @FunctionalInterface, deci are o singura metoda abstracta, validate, si poate fi implementata de o lambda.

Metoda andThen primeste un al doilea validator si intoarce un validator nou. Ea construieste o lambda care, atunci cand va fi folosita, apeleaza intai validarea curenta si apoi pe cealalta. Daca prima arunca exceptie, a doua nu mai ruleaza.

In main, maxLengthRule, regula noua (numele de cel mult 50 de caractere) este scrisa ca lambda si compusa prin
new UserValidation().andThen(maxLengthRule).

Nu a fost nevoie de o clasa noua si clasa UserValidation nu a fost modificata.

Predicate<E> in cautari
Repository are metoda default  List<E> findAll(Predicate<E> filter), care intoarce entitatile ce indeplinesc conditia primita.
Conditia vine din afara, deci repository-ul nu mai are nevoie de metode de tipul findByLastName.

Criteriile sunt metode statice in service.UserCriteria (lastNameStartsWith, firstNameStartsWith) care intorc Predicate<User>. 
Ele pot fi combinate cu and, or, negate si Predicate.not, pentru ca acestea sunt metode default ale lui Predicate.

Supplier in RepositoryFactory

Factory-ul nu mai foloseste switch. In loc de ramuri de cod, exista un dictionar
(EnumMap) in care cheia este tipul de persistenta (MEMORY, FILE, DATABASE), iar valoarea este o lambda de tip Supplier.
 MEMORY   -> creeaza InMemoryRepository
 FILE     -> citeste calea din config si creeaza UserFileRepository
 DATABASE -> creeaza UserDbRepository
Cand se construieste map-ul nu se creeaza nimic; se scoate din map doar reteta tipului configurat si se executa prin apelul get().

Comparator
Alegerea celei mai sociabile comunitati se face cu max(Comparator.comparingInt(...)), fara comparatori scrisi de mana si fara
scaderi de forma (a, b) -> a - b.

Referinte la metode - cele patru tipuri
- metoda statica: Objects::nonNull, in UserService.getFriends
- instanta a unui obiect anume: userRepository::findOne,
  friendshipRepository::delete, loadWarnings::add
- instanta a unui obiect oarecare: User::getID, Friendship::getID,
  this::createEntityAsString, this::toUsers
- constructor: ArrayList::new, in Collectors.toCollection din toUser


2. OPTIONAL
 
Operatiile care pot sa nu aiba rezultat intorc sau folosesc Optional:
- UserService.findExisting: Optional.ofNullable(repo.findOne(id)) urmat de
  orElseThrow, in locul verificarii if (user == null)
- FriendshipService.find: intoarce Optional<Friendship> prin findFirst(), in loc
  de null; rezultatul este folosit cu ifPresent in addFriendship si cu
  orElseThrow in removeFriendship
- FriendshipService.checkUserExists: Optional.ofNullable urmat de orElseThrow
- generateId din ambele servicii: max() intoarce OptionalInt, extras cu orElse(0)
- CommunityService.mostSociableCommunity: max(...) intoarce Optional, prelucrat
  cu map(this::toUsers) si orElse(lista goala)
Nicaieri in proiect nu se apeleaza get() fara verificare.
 
Decizie: interfata Repository ramane cu null
Trecerea la Optional<E> ar fi insemnat modificarea semnaturilor findOne, save,
delete si update in toate cele cinci implementari si in toate serviciile, cu risc
de regresie si fara functionalitate noua. In schimb, serviciile impacheteaza
imediat rezultatul in Optional, deci null nu circula mai departe de stratul de
repository.


3. TEMPLATE METHOD SAU FUNCTION IN REPOSITORY-URILE PE FISIER

Decizie: s-a pastrat Template Method. 
Clasa abstracta AbstractFileRepository contine partea comuna (citirea si scrierea fisierului, raportarea liniilor corupte) si declara abstracte doar cele doua conversii, extractEntity si createEntityAsString. Ele sunt implementate de subclasele UserFileRepository si FriendshipFileRepository, deci conversia ajunge in clasa de baza prin MOSTENIRE. 
Varianta alternativa ar fi fost un singur FileRepository<ID, E>, fara subclase, care sa primeasca prin constructor Function<String, E> si Function<E, String>, deci compozitie in loc de mostenire.
Motivul alegerii: FriendshipFileRepository nu difera de UserFileRepository doar
prin conversia liniei. La incarcare verifica existenta utilizatorilor si
duplicatele, tine contorul nextId si suprascrie save. O pereche de Function-uri ar
fi acoperit doar conversia, deci subclasa ar fi ramas oricum. Compozitia ar fi
fost avantajoasa daca repository-urile pe fisier ar fi diferit doar prin conversii.


4. BUCLE PASTRATE

Console.run, bucla while (running): nu parcurge o colectie, ci asteapta comenzi de la tastatura.
In pachetele domain, service si repository nu a mai ramas nicio bucla clasica.
Backtracking-ul din CommunityService.longestPathFrom a fost rescris cu
filter -> mapToInt -> max().orElse(0). Acumulatorul nu mai este o variabila locala
modificata in bucla, lucru care nici nu ar fi compilat intr-o lambda, ci
rezultatul operatiei terminale max(). Recursivitatea si marcarea nodurilor in
onPath raman, pentru ca tin de algoritm; stream-ul fiind secvential, onPath este
readus la starea corecta inainte de evaluarea urmatorului vecin.




5. TABEL INAINTE/ DUPA (bucle inlocuite cu stream-uri)


Nr | Clasa.metoda                        | Inainte (Lab 3)                      | Dupa (Lab 4)
---+-------------------------------------+--------------------------------------+--------------------------------------------------
 1 | UserService.getFriends              | for + if + add intr-o lista          | filter -> map -> map -> filter(Objects::nonNull)
   |                                     | exterioara                           | -> collect(toList)
 2 | UserService.removeUser              | doua for-uri: adunare ID-uri, apoi   | filter -> map(Friendship::getID) -> collect
   |                                     | stergere                             | -> forEach(friendshipRepository::delete)
 3 | UserService.generateId              | for cu "if (id > max) max = id"      | mapToInt(User::getID) -> max() -> orElse(0) + 1
 4 | FriendshipService.generateId        | for cu "if (id > max) max = id"      | mapToInt(Friendship::getID) -> max() -> orElse(0) + 1
 5 | FriendshipService.find              | for + return la prima potrivire,     | filter -> findFirst(), care intoarce Optional
   |                                     | altfel null                          |
 6 | AbstractFileRepository.load         | while ((line = reader.readLine())    | Files.lines in try-with-resources -> collect;
   |                                     | != null) cu contor pentru numarul    | IntStream.range(0, lines.size()) -> filter
   |                                     | liniei                               | -> forEach
 7 | AbstractFileRepository.writeToFile  | for + writer.write pe fiecare        | map(this::createEntityAsString) -> collect
   |                                     | entitate                             | -> Files.write(path, linii)
 8 | CommunityService.mostSociable...    | bucla care tine minte best si        | max(Comparator.comparingInt(...))
   |                                     | bestLength                           | -> map(this::toUsers) -> orElse(lista goala)
 9 | CommunityService.dfs,               | for + if + add                       | filter -> forEach; map(this::toUsers)
   | connectedComponents, getCommunities,|                                      | -> collect; mapToInt -> max -> orElse(0)
   | toUsers, longestPathLength,         |                                      |
   | longestPathInComponent              |                                      |
10 | FriendshipFileRepository            | for + if pentru detectarea           | anyMatch(existing ->
   | .extractEntity                      | duplicatelor                         | existing.sameUsers(f))



6.EXCEPTII CHECKED IN LAMBDA

IOException aruncata de Files.lines si Files.write este prinsa si impachetata in
RepositoryException, care este unchecked, pastrand cauza originala. Astfel,
lambda-urile si stream-urile nu propaga exceptii checked.


7. VERSIONARE
Proiectul este versionat cu Git. Primul commit (Lab3 baseline) contine solutia
laboratorului 3, iar refactorizarea este impartita pe commit-uri separate, cate
unul pentru fiecare pas.













