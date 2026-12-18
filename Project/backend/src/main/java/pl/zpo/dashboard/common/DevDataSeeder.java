package pl.zpo.dashboard.common;

import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import pl.zpo.dashboard.availability.Absence;
import pl.zpo.dashboard.availability.AbsenceRepository;
import pl.zpo.dashboard.availability.AbsenceType;
import pl.zpo.dashboard.availability.DeputyAssignment;
import pl.zpo.dashboard.availability.DeputyAssignmentRepository;
import pl.zpo.dashboard.org.Department;
import pl.zpo.dashboard.org.DepartmentRepository;
import pl.zpo.dashboard.org.Role;
import pl.zpo.dashboard.org.User;
import pl.zpo.dashboard.org.UserRepository;
import pl.zpo.dashboard.templates.*;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Zasila bazę profilu "dev" realistyczną strukturą firmy produkcyjnej (9 działów,
 * ~150 pracowników, zastępstwa z priorytetami oraz nieobecności relatywne do bieżącej
 * daty).
 * Idempotentny: pomija zasilanie, jeśli w bazie istnieją już działy.
 */
@Component
@Profile("dev")
public class DevDataSeeder implements ApplicationRunner {

  private static final Logger log = LoggerFactory.getLogger(DevDataSeeder.class);

  // Tymczasowy placeholder; w Sprincie 4 zastąpimy prawdziwym hashem BCrypt przez
  // PasswordEncoder.
  private static final String DEV_PASSWORD_HASH = "DEV_PLACEHOLDER_HASH";

  private static final String[] FIRST_NAMES = {
      "Adam", "Andrzej", "Bartosz", "Damian", "Dawid", "Grzegorz", "Jakub", "Jan",
      "Kamil", "Krzysztof", "Łukasz", "Maciej", "Marcin", "Mateusz", "Michał", "Paweł",
      "Piotr", "Rafał", "Robert", "Sebastian", "Szymon", "Tomasz", "Wojciech", "Zbigniew",
      "Agnieszka", "Aleksandra", "Anna", "Barbara", "Beata", "Dorota", "Ewa", "Joanna",
      "Justyna", "Karolina", "Katarzyna", "Magdalena", "Małgorzata", "Marta", "Monika",
      "Natalia"
  };

  private static final String[] LAST_NAMES = {
      "Nowak", "Kowalski", "Wiśniewski", "Wójcik", "Kowalczyk", "Kamiński",
      "Lewandowski", "Zieliński",
      "Szymański", "Woźniak", "Dąbrowski", "Kozłowski", "Jankowski", "Mazur",
      "Kwiatkowski", "Krawczyk",
      "Piotrowski", "Grabowski", "Nowakowski", "Pawłowski", "Michalski", "Nowicki",
      "Adamczyk", "Dudek",
      "Zając", "Wieczorek", "Jabłoński", "Król", "Majewski", "Olszewski", "Jaworski",
      "Wróbel",
      "Malinowski", "Pawlak", "Witkowski", "Walczak", "Stępień", "Górski", "Rutkowski",
      "Michalak"
  };

  private final DepartmentRepository departmentRepository;
  private final UserRepository userRepository;
  private final AbsenceRepository absenceRepository;
  private final DeputyAssignmentRepository deputyAssignmentRepository;
  private final RequestTemplateRepository requestTemplateRepository;
  private final Clock clock;

  public DevDataSeeder(
      DepartmentRepository departmentRepository,
      UserRepository userRepository,
      AbsenceRepository absenceRepository,
      DeputyAssignmentRepository deputyAssignmentRepository,
      RequestTemplateRepository requestTemplateRepository,
      Clock clock
  ) {
    this.departmentRepository = departmentRepository;
    this.userRepository = userRepository;
    this.absenceRepository = absenceRepository;
    this.deputyAssignmentRepository = deputyAssignmentRepository;
    this.requestTemplateRepository = requestTemplateRepository;
    this.clock = clock;
  }


  @Override
  @Transactional
  public void run(ApplicationArguments args) {
    Instant now = Instant.now(clock);
    LocalDate today = LocalDate.now(clock);

    seedTemplates(now);

    if (departmentRepository.count() > 0 || userRepository.count() > 0) {
      log.info("DevDataSeeder: organizacja zawiera już dane — pomijam zasilanie struktury.");
      return;
    }

    // 1. Działy (4 produkcyjne blue collar + 5 biurowych white collar)
    Department qualityControl = saveDepartment("Kontrola jakości", now);
    Department injection = saveDepartment("Wtrysk", now);
    Department paintShop = saveDepartment("Lakiernia", now);
    Department assembly = saveDepartment("Montaż", now);
    Department planning = saveDepartment("Planowanie", now);
    Department purchasing = saveDepartment("Zakupy i obsługa klienta", now);
    Department techSales = saveDepartment("Techniczno-handlowy", now);
    Department hr = saveDepartment("Kadry", now);
    Department boardDept = saveDepartment("Zarząd", now);

    // 2. Zarząd i Administrator (5 osób w dziale Zarząd)
    User ceo = saveUser("ceo", "Janusz", "Kamiński", boardDept, null,
        Set.of(Role.CEO, Role.BOARD, Role.EMPLOYEE), now);
    User boardOps = saveUser("board.ops", "Marek", "Zieliński", boardDept, ceo,
        Set.of(Role.BOARD, Role.EMPLOYEE), now);
    User boardCom = saveUser("board.com", "Ewa", "Wiśniewska", boardDept, ceo,
        Set.of(Role.BOARD, Role.EMPLOYEE), now);
    User boardFin = saveUser("board.fin", "Robert", "Dąbrowski", boardDept, ceo,
        Set.of(Role.BOARD, Role.EMPLOYEE), now);
    User admin = saveUser("admin", "Tomasz", "Kowalczyk", boardDept, ceo,
        Set.of(Role.ADMIN, Role.EMPLOYEE), now);

    // 3. Kadry (5 osób; kierownik Kadr to zwykły DEPARTMENT_MANAGER + HR, rewizja D-02)
    User hrManager = saveUser("hr.manager", "Katarzyna", "Nowak", hr, boardFin,
        Set.of(Role.DEPARTMENT_MANAGER, Role.HR, Role.EMPLOYEE), now);
    User hrSpecialist = saveUser("hr.specialist", "Anna", "Mazur", hr, hrManager,
        Set.of(Role.HR, Role.EMPLOYEE), now);
    User hrPayroll = saveUser("hr.payroll", "Magdalena", "Krawczyk", hr, hrManager,
        Set.of(Role.HR, Role.EMPLOYEE), now);
    User hrRecruiter = saveUser("hr.recruiter", "Karolina", "Wójcik", hr, hrManager,
        Set.of(Role.HR, Role.EMPLOYEE), now);
    User hrTraining = saveUser("hr.training", "Marta", "Pawlak", hr, hrManager,
        Set.of(Role.HR, Role.EMPLOYEE), now);

    // 4. Działy white collar (Planowanie: 7, Zakupy: 8, Techniczno-handlowy: 6)
    User planningManager = saveUser("planowanie.manager", "Piotr", "Lewandowski",
        planning, boardOps,
        Set.of(Role.DEPARTMENT_MANAGER, Role.EMPLOYEE), now);
    User planningDeputy = saveUser("planowanie.deputy", "Monika", "Jankowska", planning
        , planningManager,
        Set.of(Role.EMPLOYEE), now);
    List<User> planningWorkers = seedDepartmentEmployees("planowanie", planning,
        planningManager, 5, 0, now);

    User purchasingManager = saveUser("zakupy.manager", "Agnieszka", "Szymańska",
        purchasing, boardCom,
        Set.of(Role.DEPARTMENT_MANAGER, Role.EMPLOYEE), now);
    User purchasingDeputy = saveUser("zakupy.deputy", "Kamil", "Woźniak", purchasing,
        purchasingManager,
        Set.of(Role.EMPLOYEE), now);
    List<User> purchasingWorkers = seedDepartmentEmployees("zakupy", purchasing,
        purchasingManager, 6, 7, now);

    User techSalesManager = saveUser("handlowy.manager", "Grzegorz", "Kozłowski",
        techSales, boardCom,
        Set.of(Role.DEPARTMENT_MANAGER, Role.EMPLOYEE), now);
    User techSalesDeputy = saveUser("handlowy.deputy", "Joanna", "Grabowska", techSales
        , techSalesManager,
        Set.of(Role.EMPLOYEE), now);
    List<User> techSalesWorkers = seedDepartmentEmployees("handlowy", techSales,
        techSalesManager, 4, 15, now);

    // 5. Działy blue collar (po 30 osób w każdym: 1 kierownik + 2 zastępców + 1
    // kluczowy pracownik + 26 pracowników)
    // 5a. Wtrysk — scenariusz kluczowy: kierownik na L4, zastępca priorytet 1 dostępny
    User wtryskManager = saveUser("wtrysk.manager", "Krzysztof", "Piotrowski",
        injection, boardOps,
        Set.of(Role.DEPARTMENT_MANAGER, Role.EMPLOYEE), now);
    User wtryskDeputy1 = saveUser("wtrysk.deputy1", "Paweł", "Michalski", injection,
        wtryskManager,
        Set.of(Role.DEPARTMENT_MANAGER, Role.EMPLOYEE), now);
    User wtryskDeputy2 = saveUser("wtrysk.deputy2", "Rafał", "Nowicki", injection,
        wtryskManager,
        Set.of(Role.EMPLOYEE), now);
    User wtryskWorker = saveUser("wtrysk.worker", "Jan", "Kowalski", injection,
        wtryskManager,
        Set.of(Role.EMPLOYEE), now);
    List<User> wtryskTeam = seedDepartmentEmployees("wtrysk", injection, wtryskManager,
        26, 20, now);

    // 5b. Montaż — scenariusz D-09: kierownik na L4, zastępca 1 na urlopie -> trafia
    // do zastępcy 2
    User montazManager = saveUser("montaz.manager", "Andrzej", "Adamczyk", assembly,
        boardOps,
        Set.of(Role.DEPARTMENT_MANAGER, Role.EMPLOYEE), now);
    User montazDeputy1 = saveUser("montaz.deputy1", "Łukasz", "Dudek", assembly,
        montazManager,
        Set.of(Role.DEPARTMENT_MANAGER, Role.EMPLOYEE), now);
    User montazDeputy2 = saveUser("montaz.deputy2", "Mateusz", "Zając", assembly,
        montazManager,
        Set.of(Role.EMPLOYEE), now);
    User montazWorker = saveUser("montaz.worker", "Bartosz", "Wieczorek", assembly,
        montazManager,
        Set.of(Role.EMPLOYEE), now);
    List<User> montazTeam = seedDepartmentEmployees("montaz", assembly, montazManager,
        26, 50, now);

    // 5c. Lakiernia — scenariusz eskalacji + RB-02: kierownik i zastępca 1 niedostępni,
    //     zastępca 2 to sam wnioskodawca (lakiernia.worker) -> eskalacja do board.ops
    //     (D-02)
    User lakierniaManager = saveUser("lakiernia.manager", "Marcin", "Jabłoński",
        paintShop, boardOps,
        Set.of(Role.DEPARTMENT_MANAGER, Role.EMPLOYEE), now);
    User lakierniaDeputy1 = saveUser("lakiernia.deputy1", "Michał", "Król", paintShop,
        lakierniaManager,
        Set.of(Role.DEPARTMENT_MANAGER, Role.EMPLOYEE), now);
    User lakierniaWorker = saveUser("lakiernia.worker", "Dawid", "Majewski", paintShop,
        lakierniaManager,
        Set.of(Role.EMPLOYEE), now);
    List<User> lakierniaTeam = seedDepartmentEmployees("lakiernia", paintShop,
        lakierniaManager, 27, 80, now);

    // 5d. Kontrola jakości — szczęśliwa ścieżka (kierownik dostępny), wspólny zastępca
    // N:M
    User kjManager = saveUser("kj.manager", "Beata", "Olszewska", qualityControl,
        boardOps,
        Set.of(Role.DEPARTMENT_MANAGER, Role.EMPLOYEE), now);
    User kjDeputy1 = saveUser("kj.deputy1", "Dorota", "Jaworska", qualityControl,
        kjManager,
        Set.of(Role.EMPLOYEE), now);
    User kjWorker = saveUser("kj.worker", "Szymon", "Wróbel", qualityControl, kjManager,
        Set.of(Role.EMPLOYEE), now);
    List<User> kjTeam = seedDepartmentEmployees("kj", qualityControl, kjManager, 27,
        110, now);

    // 6. Zastępstwa (decyzja D-09: wielu zastępców z priorytetem, relacja N:M)
    List<DeputyAssignment> deputies = List.of(
        // Wtrysk: priorytet 1 dostępny (scenariusz kluczowy)
        new DeputyAssignment(wtryskManager, wtryskDeputy1, 1, now),
        new DeputyAssignment(wtryskManager, wtryskDeputy2, 2, now),
        // Montaż: priorytet 1 na urlopie, priorytet 2 dostępny
        new DeputyAssignment(montazManager, montazDeputy1, 1, now),
        new DeputyAssignment(montazManager, montazDeputy2, 2, now),
        // Lakiernia: priorytet 1 na L4, priorytet 2 to lakiernia.worker (test RB-02 +
        // eskalacji)
        new DeputyAssignment(lakierniaManager, lakierniaDeputy1, 1, now),
        new DeputyAssignment(lakierniaManager, lakierniaWorker, 2, now),
        // Kontrola jakości: planowanie.manager zastępuje wiele działów (relacja N:M)
        new DeputyAssignment(kjManager, planningManager, 1, now),
        new DeputyAssignment(kjManager, kjDeputy1, 2, now),
        // Działy white collar i Kadry
        new DeputyAssignment(planningManager, planningDeputy, 1, now),
        new DeputyAssignment(purchasingManager, purchasingDeputy, 1, now),
        new DeputyAssignment(purchasingManager, planningManager, 2, now),
        new DeputyAssignment(techSalesManager, techSalesDeputy, 1, now),
        new DeputyAssignment(hrManager, hrSpecialist, 1, now),
        new DeputyAssignment(hrManager, hrPayroll, 2, now),
        new DeputyAssignment(boardOps, boardFin, 1, now),
        new DeputyAssignment(boardCom, boardFin, 1, now)
    );
    deputyAssignmentRepository.saveAll(deputies);

    // 7. Nieobecności relatywne do today — gotowe pod wszystkie scenariusze testowe
    List<Absence> absences = new ArrayList<>(List.of(
        // Scenariusz kluczowy (Wtrysk): kierownik na L4
        new Absence(wtryskManager, AbsenceType.SICK_LEAVE, today.minusDays(2),
            today.plusDays(5), now),
        // Scenariusz D-09 (Montaż): kierownik na L4, zastępca 1 na urlopie ->
        // przejmuje zastępca 2
        new Absence(montazManager, AbsenceType.SICK_LEAVE, today.minusDays(1),
            today.plusDays(4), now),
        new Absence(montazDeputy1, AbsenceType.VACATION, today.minusDays(3),
            today.plusDays(3), now),
        // Scenariusz eskalacji + RB-02 (Lakiernia): kierownik na urlopie, zastępca 1
        // na L4
        new Absence(lakierniaManager, AbsenceType.VACATION, today, today.plusDays(6),
            now),
        new Absence(lakierniaDeputy1, AbsenceType.SICK_LEAVE, today.minusDays(1),
            today.plusDays(2), now),
        // Kontrola jakości: zastępca 2 na urlopie rodzicielskim
        new Absence(kjDeputy1, AbsenceType.PARENTAL, today.minusDays(14),
            today.plusDays(30), now),
        // Kadry: jeden ze specjalistów na urlopie (pozostali w kolejce roli HR są
        // dostępni)
        new Absence(hrRecruiter, AbsenceType.VACATION, today.minusDays(2),
            today.plusDays(2), now),
        // Przypadki graniczne i historyczne/przyszłe (pod testy RB-05 i dat granicznych)
        new Absence(wtryskWorker, AbsenceType.VACATION, today.minusDays(20),
            today.minusDays(15), now),
        new Absence(wtryskWorker, AbsenceType.VACATION, today.plusDays(14),
            today.plusDays(18), now),
        new Absence(montazWorker, AbsenceType.SICK_LEAVE, today.minusDays(10),
            today.minusDays(1), now),
        new Absence(kjWorker, AbsenceType.VACATION, today.plusDays(1),
            today.plusDays(5), now),
        new Absence(planningWorkers.getFirst(), AbsenceType.VACATION, today, today, now),
        new Absence(purchasingWorkers.getFirst(), AbsenceType.SICK_LEAVE,
            today.minusDays(3), today, now),
        new Absence(techSalesWorkers.getFirst(), AbsenceType.VACATION,
            today.plusDays(7), today.plusDays(11), now),
        // Przykładowe nieobecności operacyjne w zespołach produkcyjnych
        new Absence(wtryskTeam.get(0), AbsenceType.SICK_LEAVE, today.minusDays(1),
            today.plusDays(3), now),
        new Absence(wtryskTeam.get(1), AbsenceType.VACATION, today.plusDays(2),
            today.plusDays(9), now),
        new Absence(wtryskTeam.get(2), AbsenceType.UNAUTHORIZED, today, today, now),
        new Absence(montazTeam.get(0), AbsenceType.PARENTAL, today.minusDays(30),
            today.plusDays(60), now),
        new Absence(montazTeam.get(1), AbsenceType.SICK_LEAVE, today.minusDays(4),
            today.plusDays(1), now),
        new Absence(lakierniaTeam.get(0), AbsenceType.VACATION, today.minusDays(2),
            today.plusDays(4), now),
        new Absence(kjTeam.get(0), AbsenceType.SICK_LEAVE, today, today.plusDays(2), now),
        new Absence(hrTraining, AbsenceType.VACATION, today.plusDays(10),
            today.plusDays(14), now),
        new Absence(admin, AbsenceType.VACATION, today.plusDays(21), today.plusDays(25)
            , now)
    ));
    absenceRepository.saveAll(absences);

    log.info(
        "DevDataSeeder: zasilono {} działów, {} użytkowników, {} zastępstw, {} nieobecności i {} szablonów.",
        departmentRepository.count(),
        userRepository.count(),
        deputyAssignmentRepository.count(),
        absenceRepository.count(),
        requestTemplateRepository.count()
    );
  }

  private void seedTemplates(Instant now) {
    if (requestTemplateRepository.count() > 0) {
      log.info("DevDataSeeder: szablony wniosków już istnieją — pomijam zasilanie szablonów.");
      return;
    }

    requestTemplateRepository.saveAll(List.of(
        new RequestTemplate(
            "Wniosek urlopowy",
            "Wniosek o urlop wypoczynkowy, na żądanie lub okolicznościowy.",
            RequestTemplateKind.LEAVE,
            RequestTemplatePathType.DEFAULT,
            null,
            List.of(
                new FieldDefinition.DateRangeField("leavePeriod", "Okres urlopu", true, true),
                new FieldDefinition.SelectField("leaveType", "Rodzaj urlopu", true,
                    List.of("Wypoczynkowy", "Na żądanie", "Okolicznościowy")),
                new FieldDefinition.TextField("notes", "Uwagi", false, 500)
            ),
            true,
            now
        ),
        new RequestTemplate(
            "Zaświadczenie o zatrudnieniu",
            "Wniosek o wystawienie zaświadczenia o zatrudnieniu i zarobkach przez dział Kadr.",
            RequestTemplateKind.ADMINISTRATIVE,
            RequestTemplatePathType.FIXED,
            List.of(Role.HR),
            List.of(
                new FieldDefinition.SelectField("purpose", "Cel zaświadczenia", true,
                    List.of("Bank / kredyt", "Urzędowy", "Inny")),
                new FieldDefinition.DateField("neededBy", "Potrzebne na dzień", true),
                new FieldDefinition.TextField("additionalInfo", "Dodatkowe informacje", false, 300)
            ),
            true,
            now
        ),
        new RequestTemplate(
            "Wniosek o odbiór nadgodzin",
            "Wniosek o odbiór wypracowanych nadgodzin w wybranym dniu.",
            RequestTemplateKind.GENERIC,
            RequestTemplatePathType.DEFAULT,
            null,
            List.of(
                new FieldDefinition.DateField("targetDay", "Dzień odbioru", true),
                new FieldDefinition.TextField("hoursCount", "Liczba godzin", true, 10),
                new FieldDefinition.TextField("notes", "Uwagi", false, 300)
            ),
            true,
            now
        ),
        new RequestTemplate(
            "Wniosek o dofinansowanie szkolenia",
            "Wniosek o zgodę i finansowanie szkolenia zewnętrznego lub kursu.",
            RequestTemplateKind.FINANCE,
            RequestTemplatePathType.FIXED,
            List.of(Role.HR, Role.BOARD),
            List.of(
                new FieldDefinition.TextField("courseName", "Nazwa szkolenia", true, 200),
                new FieldDefinition.DateRangeField("coursePeriod", "Termin szkolenia", true, false),
                new FieldDefinition.TextField("estimatedCost", "Szacowany koszt (PLN)", true, 30)
            ),
            true,
            now
        )
    ));
  }

  private Department saveDepartment(String name, Instant now) {
    return departmentRepository.save(new Department(name, now));
  }

  private User saveUser(
      String username,
      String firstName,
      String lastName,
      Department department,
      @Nullable User supervisor,
      Set<Role> roles,
      Instant now
  ) {
    return userRepository.save(new User(
        username,
        DEV_PASSWORD_HASH,
        firstName,
        lastName,
        department,
        supervisor,
        roles,
        now
    ));
  }

  private List<User> seedDepartmentEmployees(
      String prefix,
      Department department,
      User supervisor,
      int count,
      int nameOffset,
      Instant now
  ) {
    List<User> batch = new ArrayList<>(count);
    for (int i = 1; i <= count; i++) {
      int idx = nameOffset + i;
      String firstName = FIRST_NAMES[idx % FIRST_NAMES.length];
      String lastName = LAST_NAMES[(idx * 7) % LAST_NAMES.length];
      String username = String.format("%s.pracownik%02d", prefix, i);
      batch.add(new User(
          username,
          DEV_PASSWORD_HASH,
          firstName,
          lastName,
          department,
          supervisor,
          Set.of(Role.EMPLOYEE),
          now
      ));
    }
    return userRepository.saveAll(batch);
  }
}
