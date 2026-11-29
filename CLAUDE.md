# CLAUDE.md

Guidance for working in this repository.

## What this project is

Jakarta Persistence mappings of three Microsoft SQL Server sample databases, one Maven module per database:
`-adventureworks`, `-futonmanufacturing`, `-wideworldimporters`. Each depends on `-common`, which holds what they
share, and on nothing of the others, tests included. See `README.md` for the type mappings and the identifiers chosen.

## The module, as it stands (absolute rules)

- **Hibernate ORM only.** The provider is Hibernate ORM, a provided dependency; there is no provider profile.
  EclipseLink was dropped: what it does depends on the database, the driver and the provider together (here it binds a
  NULL with the driver's own `GEOGRAPHY` type, which the driver rejects), and the mysql and oracle projects keep both
  providers.
- **Main holds mapped superclasses; the entities are test code.** Main is a package per schema,
  `<database>.mapped.<schema>` (the schema in lower case): `Mapped<Entity>` per table and view and `<Entity>Id`
  per composite key (an `@IdClass` or an `@Embeddable`, which no class extends, so it carries no `Mapped` prefix).
  No association, fetch type, cascade or named query in main. Each entity, its keyless class and its IT are in
  `<database>.<schema>`; the test bases and the exercises stay in `<database>`.
- **A composite key is an `@IdClass` or an `@EmbeddedId`, by what it is made of**, and the mapped superclass fixes
  which; the entity does not choose.
  - `@EmbeddedId` with `@MapsId`, when every key column is a foreign key to another entity's `@Id` of the same Java
    type (a link table): `ProductModelIllustration`, `ProductModelProductDescriptionCulture`, `ProductProductPhoto`,
    `BusinessEntityContact`, `CountryRegionCurrency`, `PersonCreditCard`, `SalesOrderHeaderSalesReason`. The id class
    is an `@Embeddable` which maps the key columns. **The entity declares the `@EmbeddedId`, not the mapped
    superclass**, as in `oracle-sample-schemas-persistence`: an `@EmbeddedId` of a type variable in a mapped
    superclass (the `MappedWithEmbeddedId<T>` this project had) is read by EclipseLink 5.0 as `String`
    (EclipseLink-7246), and `hibernate-processor` checks a Jakarta Data repository's inherited `findById` and
    `deleteById` against the type variable ("matching field has type 'T'"). The mapped superclass extends nothing for
    the key; it holds `ATTRIBUTE_NAME_ID_` (`"id_"`), an `ATTRIBUTE_PATH_ID_<COLUMN>` per key column, a
    `protected abstract <Entity>Id getId_()`, which its `final` `equals` and its `toString` read, and its `hashCode`.
    The entity holds `@Valid @NotNull @EmbeddedId private <Entity>Id id_`, `null` until persist creates it, overrides
    `getId_()`, `protected`, and has no setter; it puts `@MapsId(<Entity>Id.ATTRIBUTE_NAME_<COLUMN>)` on each
    association of the key, which writes its column, and has no setter for them. Its `<Entity>_Test` gives
    EqualsVerifier two ids for the `id_` field.
  - `@IdClass` otherwise: a key with a value of the row's own (a date, a number, an `IDENTITY` column), a view, and
    `BusinessEntityAddress`, `ProductInventory`, `ProductVendor` and `SpecialOfferProduct` (the book quotes both as
    `@IdClass`). The `@Id` attributes stay in the mapped superclass: a key column which is a foreign key has a
    `protected` getter and setter; a value of the row's own a `public` getter and a `protected` setter.
    `SpecialOfferProduct`'s key getters are `public`, since `SalesOrderDetail` references the key with a composite
    foreign key.
  - Either way, `equals` and `hashCode` are `final` and read the key through its getters, never the fields, so that a
    Hibernate proxy, whose own fields are unset, answers; the getters are `protected` or `public`, never
    package-private, since a proxy is a subclass in the entity's package. Where the key is assigned only on persist
    (`@MapsId`, an `IDENTITY` column), `equals` holds only once every key attribute is assigned, and `hashCode` is the
    same for every instance.
  - The entity's `public static of(...)` takes the associations and values of the key, in key order, and sets them;
    nothing else changes them. Its persister persists `of(...)`, and copies into it what the randomizer fills.
  - The id class has `ATTRIBUTE_NAME_*` constants, `@NotNull` attributes and `final` `equals` and `hashCode` over
    its getters, and a `<Entity>Id_Test` (a `_NonEntity_Test`: `toString`, EqualsVerifier and the accessors) with its
    `<Entity>Id_Randomizer`, in `<database>.mapped.<schema>` of the tests.
- **Every `@Column` and `@JoinColumn` names `nullable`, `insertable` and `updatable`**, even where they take their
  default values.
- **Descriptions come from the database**, through the queries of each module's `src/test/sql/__.sql`, verbatim: a
  column's is its `@Column(comment = ...)`, a table's the entity's `@Table(comment = ...)` and, since a mapped
  superclass has no `@Table`, the mapped superclass's `@MsDescription`, as `oracle-sample-schemas-persistence` does
  with `@OraComment`.
- **A read-only `rowguid` has no setter.** Every table's `rowguid` is filled by the database's `DEFAULT (newid())` and
  never written; `Production.Document`'s, its `@Id`, and the views' keep theirs.
- **Every entity name carries its schema**, with no exception: `@Entity(name = "<Schema><Entity>")`, the schema as
  the database spells it with its first letter in upper case (`SalesCustomer`, `HumanResourcesEmployee`, `DboItem`).
  A class is named after its table within its schema, never with a schema prefix; where one class uses two of the
  same simple name, the second is qualified.
- **A foreign-key column takes its key's Java type, and has no `@Min` or `@Max`**, wherever it is mapped (a mapped
  superclass, an id class): the key, not the column's own declaration, decides both. `ATTRIBUTE_MAPPINGS.asciidoc`, at the root of the book's repository,
  checks every foreign key against its key.
- **A foreign-key column is read-only in the mapped superclass** unless the column is part of the primary key or of
  another foreign key; then the basic attribute writes it and the association is read-only, except under an
  `@EmbeddedId`, where the association writes it through `@MapsId`. A column has exactly one writable mapping.
- **Two persistence units: `<database>-it` on SQL Server, `<database>-test` on H2.** `<database>-it` is the database
  `compose.yaml` brings up; a test that needs it is a `*_PersistenceIT`, run by failsafe (`-Pfailsafe`).
  `compose.yaml` runs one SQL Server, the official image, on port 1433, holding the three databases; the
  `jinahya/sql-server-samples` images are not run, but mounted for their backups and scripts, which
  `opt/sample-databases/load.sh` loads. Every `-it` unit connects as `dmlonly`, a login with `sa`'s password and a user
  in each database, granted `SELECT`, `INSERT`, `UPDATE`, `DELETE` and `EXECUTE` on it and no DDL; a test which needs
  more is given it there, with the reason, never by connecting as `sa`.
  `<database>-test` is an in-memory H2 database whose schema Hibernate ORM generates from the mappings; each entity's
  `*_PersistenceTest`, run by surefire, tests the mapping on it. **Nothing of the ITs changes for H2**: the `-it` unit,
  the ITs, and the randomizers and persisters both share stay as SQL Server needs them. What H2 needs comes through
  Jakarta Persistence's schema generation, a create script and a load script of seeds, generated from the database;
  a `*_PersistenceTest` which still cannot work is `@Disabled` with the reason. `SQL_SERVER_H2.asciidoc`, at the root of the book's repository, holds every H2 decision.
  `-common` has no persistence unit; its `*Test`s, run by surefire, test what needs no database (the `hierarchyid` and
  `geography` codecs), and a database module's ITs test them against SQL Server. The other surefire tests, which need
  no database either, are each module's `<Entity>_Test`s and AdventureWorks' `<Entity>Id_Test`s, of the id classes.
- **Exercises are registered.** Each module's `EXERCISES.asciidoc` states every problem, and the `EXERCISES.yaml`
  beside it registers every id, `<DB>_<SCHEMA>_<TIER>_<NN>` (`AW`, `FUTON`, `WWI`), with its `sql` file and its
  `test`, `<Database>_Exercises_PersistenceIT.<ID>_Test`. Ids are permanent: a new exercise takes the next unused
  number of its schema and tier, and a removed one is marked `retired: true`, never reused. The id is the asciidoc
  anchor and heading prefix, and the marker above the statement in the `.sql` file.
- **Test bases, shared as sources**, as in `oracle-sample-schemas-persistence` and `jinahya-persistence`: `__Test`,
  `__Object_Test`, `_NonEntity_Test`, `_Entity_Test`, `_Entity_PersistenceTest`, `_Entity_PersistenceIT`,
  `_Keyless_PersistenceIT`, `___Persistence_TestUtils`, `___Validation_TestUtils`, `___JsonProcessing_TestUtils`,
  `___JsonBinding_TestUtils`, `___Jackson_TestUtils` and `__Random_TestUtils` live once, in the project root's
  `src/test-shared/java`, package `com.github.jinahya.sqlserver.sample.persistence.shared`, which each database module
  adds as a test source root (`build-helper:add-test-source`, execution `add-shared-test-source`, on
  `${maven.multiModuleProjectDirectory}/src/test-shared/java`) and compiles into its own test classes; `-common` does
  not. There is no shared test module. The shared sources hold nothing particular to a module; what is stays in the
  module's own `<database>` test package: `___PersistenceIT_Utils` and `___PersistenceTest_Utils`, which name its units,
  WideWorldImporters' `___H2_TestFunctions`, and, in AdventureWorks and WideWorldImporters, an `_Entity_Test` which
  extends the shared one with the module's EqualsVerifier prefab values, and which their entity tests extend. The three
  persistence bases take the unit's name as their last constructor argument, which each subclass passes from its
  module's helper, `super(Product.class, Integer.class, ___PersistenceIT_Utils.PERSISTENCE_UNIT_NAME)`, and reach the
  factory through a `private` `applyEntityManagerFactory` / `applyEntityManager_` of their own. The library is used
  directly wherever it has the call (`JinahyaPersistenceTestUtils.applyCachedEntityManagerFactory`,
  `JinahyaEntityManagerTestUtils.selectRandomEntity*`, `EntityPersisterUtils.newPersistedInstanceOf`); its provider
  checks and conditions (`JinahyaPersistenceProviderTestUtils`, the `condition` package) are for EclipseLink and are
  not used here. `___PersistenceIT_Utils` and `___PersistenceTest_Utils` hold the entity manager factory of their unit, as
  `applyEntityManagerFactory(Function)`, and, as in `oracle-sample-schemas-persistence`, the shortcuts
  `applyEntityManager_`, `applyEntityManagerInTransactionAndRollback_` and `applyEntityManagerInTransactionAndCommit_`,
  which take a function of the factory to a function of a new entity manager, `emf -> em -> ...`; nothing of
  validation. The bases hold no entity manager, one entity manager per call. `___Persistence_TestUtils` holds only what the library has no
  single call for, `selectRandomEntityInstance(EntityManagerFactory, Class, BiFunction)`. `_Entity_PersistenceIT` runs
  `persistRandomizedEntityInstance__` and `selectRandomEntityInstance__`, and hands the instance to the hooks
  `randomizedEntityInstancePersisted__` and `randomEntityInstanceSelected__(EntityManagerFactory, EntityManager, T)`,
  as `_Entity_PersistenceTest` does and as in `oracle-sample-schemas-persistence`; an entity which is not persisted
  overrides `persistRandomizedEntityInstance__` with a `@Disabled` one. `___Validation_TestUtils` holds the
  validator factory, and `selectRandomEntityInstance__` validates the row it loads with it, since Jakarta Persistence
  validates only on persist, update and remove. `_Entity_PersistenceIT.attributePaths` resolves every `ATTRIBUTE_PATH_*`
  constant of an entity through the metamodel. `_Entity_Test`, `_Entity_PersistenceTest` and `_Entity_PersistenceIT`
  take the class of the entity's identifier too, as `U` and a constructor's `Class<U> idClass`, as in
  `oracle-sample-schemas-persistence`: the `@IdClass` (`ProductInventoryId`), the `@EmbeddedId`'s type
  (`ProductProductPhotoId`), or the `@Id`'s (`Integer`; `Long` for `MappedWithIdentityId`); the two persistence bases
  select a random identifier with it, `selectRandomEntityId_`, and a random reference, `selectRandomEntityReference_`.
  The unit-test bases (from `oracle-sample-schemas-persistence`), run by
  surefire, are `__Test`, `__Object_Test`, `_Entity_Test` and `_NonEntity_Test`, for the id classes, which only
  AdventureWorks, the one module with composite keys, uses. Every entity has an `<Entity>_Test`, which
  suppresses EqualsVerifier's `SURROGATE_KEY`, since its `equals` is by its key, and `STRICT_HASHCODE` where its
  `hashCode` is a constant, and, where the key is generated (`IDENTITY`, `SEQUENCE`, `MappedWithIdentityId`), also
  `IDENTICAL_COPY_FOR_VERSIONED_ENTITY`, since an instance whose key is not yet assigned equals only itself; as
  [EqualsVerifier's JPA guide](https://jqno.nl/equalsverifier/manual/jpa-entities/) has it, which the tests follow. An
  entity with no randomizer, a view or a table only the database writes, disables
  `toString_NotBlank_NewRandomizedInstance`, as its IT disables persisting. AdventureWorks' `_Entity_Test` gives
  EqualsVerifier two `XMLGregorianCalendar`s, which the classes binding the typed `xml` columns hold, and
  WideWorldImporters' two of `Person`, `Customer` and `Order`, whose associations are cyclic. The tests are compiled
  patched into the module, which, in FutonManufacturing and WideWorldImporters, is given `java.desktop` for
  `__Object_Test`'s `java.beans`.
- **`equals` and `hashCode` read the key through its getters, never the fields**, in every mapped superclass, so that a
  Hibernate proxy, whose own fields are unset, answers; EqualsVerifier's JPA check fails a field read.
- Member order and section markers follow `oracle-sample-schemas-persistence`'s `CLAUDE.md`: constants, nested
  types, constructors, `java.lang.Object`, accessors, then the private fields; markers padded with dashes to column
  100.
- **Prefer `Optional` over the ternary operator** for a value that depends on whether another is `null`:
  `Optional.ofNullable(x).map(f).orElse(null)`, not `x == null ? null : f(x)`.

## Dependency convergence

`enforce-dependency-convergence` runs on every module and is not skipped. Jakarta EE 11 is the only platform; the
`jakarta.*` APIs come from `jakarta.jakartaee-bom` with no version of their own. Declare any other version in the root
`pom.xml`.

`jakarta.json-api` and `jakarta.json.bind-api` are `provided`, and their implementations, Parsson and Yasson, `test`,
for every module, from the root, as in `oracle-sample-schemas-persistence`; their versions are the ones whose APIs are
the BOM's (Parsson 1.1.7: `jakarta.json-api` 2.1.3; Yasson 3.0.4: `jakarta.json.bind-api` 3.0.1), and Parsson's is the
one Yasson takes. `___JsonProcessing_TestUtils` and `___JsonBinding_TestUtils` read and write a JSON document with
them, a reader and a writer factory, and a `Jsonb`, each created once per JVM; `___Jackson_TestUtils` does the same with
an `ObjectMapper`, left as its constructor configures it, from `jackson-databind`, `test` for every module, whose
version `jackson-bom` manages.

**Every `<dependency>` names its `<scope>`**, `compile` included, though it is the default; a module's dependency
never leaves it out.
