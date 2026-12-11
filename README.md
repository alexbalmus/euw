# Entity - UseCase - Wrapper
A role-based, "contextual" OOP approach for Java inspired by ideas from DCI (Data-Context-Interaction).

Running the example:
- tested with JDK 25 & Maven 3.9.15
- building: mvn package
- running: mvn spring-boot:run

DCI is the work of Trygve Reenskaug (the originator) and Jim Coplien (leading contributor).
If you are new to DCI, then it's recommended you read the following article first:
https://fulloo.info/Documents/ArtimaDCI.html

EUW (Entity - UseCase - Wrapper) was born out of frustration with the fact that true DCI can't be implemented in plain Java.

Some key ideas behind DCI:
- two orthogonal perspectives: "what the system is" (Data) and "what the system does" (Interaction in a Context)
- explicitly capture object interaction as a network of roles played by objects in a context
- objects should initially be simple / "dumb" / data-objects: they may contain methods related to themselves (for
  validations, invariants protection etc.) but not for interaction with other objects
- objects will receive additional behavior from the roles they play in a certain context
- identity of the role-playing objects must be retained (i.e. a role *may not* be implemented as a wrapper)
  https://fulloo.info/doku.php?id=why_isn_t_it_dci_if_you_use_a_wrapper_object_to_represent_the_role

The last point is especially problematic for Java because the language does not have any feature that would 
allow to add additional behavior to existing objects, or to mimic this while retaining object identity:
https://fulloo.info/doku.php?id=can_i_use_dci_in_java

One possible solution is the use of extension methods using a third party library like Lombok, which was explored here:
https://github.com/alexbalmus/dci_java_playground

In this project though, a "rebellious" approach is taken: instead of avoiding the wrapper, it is embraced in an open, explicit and safe way.

Measures taken to alleviate the issues related to using a wrapper (which are usually the source of criticism):
- it's just a wrapper, not a Decorator, i.e. there's no common interface for the entity and the wrapper to implement
in order to avoid accidental (unwanted) use of Polymorphism
- the intent is explicit: there's an ".unwrap()" method that returns a reference to the wrapped object when needed
- each entity will be wrapped once by a single wrapper that implements its possible roles; the wrapper is initially
  referenced through the generic `Role<E>` interface, and `assignRole()` is used to get a typed role when needed (role assignment implemented with type casting).
  The same wrapper instance represents the entity when it plays different roles during a use case.

Mental model for the multi-role wrapper:
I like to think of the wrapper as some sort of vehicle, or another type of machine that encloses its subject;
for example, on a construction site the workers will perform their activities with the help of vehicles that *wrap* them;
the same vehicle may be capable of performing multiple operations, but at a given time it will only be used for one of them;
the idea is the worker does not need to change vehicles to perform different operations.

Implementation:

We start out with a generic functional/SAM (Single Abstract Method) interface called Role having a method unwrap() 
which would return a reference to the target (role playing) object (entity):

[Role](https://github.com/alexbalmus/euw/blob/main/src/main/java/com/alexbalmus/euw/common/Role.java):

`Role` is extended by role interfaces with default methods that contribute behavior. It also provides
`assignRole()`, which casts the wrapper to the requested role and reports an invalid role assignment with an
`IllegalStateException`:

```java
public interface Role<E>
{
    E unwrap();

    default <R extends Role<E>> R assignRole(final Class<R> roleType)
    {
        try
        {
            return roleType.cast(this);
        }
        catch (ClassCastException e)
        {
            throw new IllegalStateException("Attempting to play an invalid role: " + roleType.getName(), e);
        }
    }
}
```

In the provided example, [Account](https://github.com/alexbalmus/euw/blob/main/src/main/java/com/alexbalmus/euw/examples/bankaccounts/entities/Account.java)
is a simple JPA entity which will play different roles with the help of an account wrapper.

*Disclaimer: this example is solely for the purpose of showcasing EUW in a simple way and therefore it should not be viewed as a reference implementation for an actual banking system.*

The `Account_Source` and `Account_Destination` role interfaces are defined alongside `Account_Multirole` in
[`Account_Multirole.java`](https://github.com/alexbalmus/euw/blob/main/src/main/java/com/alexbalmus/euw/examples/bankaccounts/usecases/moneytransfer/Account_Multirole.java).
They use `.unwrap()` to access the underlying entity:

`Account_Multirole` extends both role interfaces. Its `wrap(...)` method returns the wrapper as a generic
`Role<Account>`, while the lambda is explicitly cast to `Account_Multirole` so its runtime object implements the
specific roles that can later be assigned:

[Account_Multirole](https://github.com/alexbalmus/euw/blob/main/src/main/java/com/alexbalmus/euw/examples/bankaccounts/usecases/moneytransfer/Account_Multirole.java):

```java
interface Account_Multirole extends Account_Source, Account_Destination
{
    static Role<Account> wrap(final Account account)
    {
        // Validations omitted for brevity
        return (Account_Multirole) () -> account;
    }
}

interface Account_Destination extends Role<Account>
{
    default void receive(final Double amount)
    {
        this.unwrap().deposit(amount);
    }
}

interface Account_Source extends Role<Account>
{
    default void transfer(final Double amount, final Account_Destination destination)
    {
        // Validations omitted for brevity
        this.unwrap().withdraw(amount);
        destination.receive(amount);
    }
}
```

Notice the use of `.unwrap()` to access the underlying (wrapped) entity.

The actual wrapper type is `Account_Multirole`, but `wrap(...)` exposes it as `Role<Account>`. The use case can
therefore hold a generic wrapper and request only the role type it needs at each point.

The use case object gathers the participating objects, assigns the necessary roles to them 
and then kicks off the execution:

[MoneyTransferUseCase](https://github.com/alexbalmus/euw/blob/main/src/main/java/com/alexbalmus/euw/examples/bankaccounts/usecases/moneytransfer/MoneyTransferUseCase.java):

```java
public class MoneyTransferUseCase
{
    private final Account_Source source;
    private final Account_Destination destination;
    private final Role<Account> temp;

    // Two args constructor omitted for brevity

    public MoneyTransferUseCase(final Account source, final Account destination, final Account temp)
    {
        // Validations omitted for brevity
        this.source = wrap(source).assignRole(Account_Source.class);
        this.destination = wrap(destination).assignRole(Account_Destination.class);
        this.temp = temp == null ? null : wrap(temp);
    }

    public void transferFromSourceToDestination(final Double amount)
    {
        //--- Interaction:
        source.transfer(amount, destination);
    }

    public void transferFromSourceToDestinationViaTemporary(final Double amount)
    {
        // Validations omitted for brevity

        var tempDestination = temp.assignRole(Account_Destination.class);
        source.transfer(amount, tempDestination);

        var tempSource = tempDestination.assignRole(Account_Source.class);
        tempSource.transfer(amount, destination);
    }
}
```

Notice how a particular role is selected using the ".assignRole()" method:

```java
    this.source = wrap(source).assignRole(Account_Source.class);
```

Also see [MoneyTransferUseCaseTest#testIdentity](https://github.com/alexbalmus/euw/blob/main/src/test/java/com/alexbalmus/euw/examples/bankaccounts/usecases/moneytransfer/MoneyTransferUseCaseTest.java#L51)

Finally, the interaction takes place: while a basic Account object only has methods related to its own properties, 
the wrapper brings interaction to the table (in this case transferring an amount to another account) and works together
with the underlying entity to create the synergy that mimics the idea of an object gaining additional capabilities:

```java
    //--- Interaction:
    source.transfer(amount, destination);
```

Notice how the same wrapper can be assigned different roles in multiple steps of the temporary-account transfer:

```java
        var tempDestination = temp.assignRole(Account_Destination.class);
        source.transfer(amount, tempDestination);

        var tempSource = tempDestination.assignRole(Account_Source.class);
        tempSource.transfer(amount, destination);
```


References:

https://fulloo.info/ 

https://fulloo.info/Documents/ArtimaDCI.html

https://en.wikipedia.org/wiki/Data,_context_and_interaction

https://gist.github.com/kt3k/8312661
