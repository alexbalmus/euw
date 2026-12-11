package com.alexbalmus.euw.examples.bankaccounts.usecases.moneytransfer;

import static com.alexbalmus.euw.examples.bankaccounts.usecases.moneytransfer.Account_Multirole.wrap;

import java.util.Objects;

import com.alexbalmus.euw.common.Role;
import com.alexbalmus.euw.examples.bankaccounts.entities.Account;


public class MoneyTransferUseCase
{
    private final Account_Source source;
    private final Account_Destination destination;
    private final Role<Account> temp;

    public MoneyTransferUseCase(final Account source, final Account destination)
    {
        this(source, destination, null);
    }

    public MoneyTransferUseCase(final Account source, final Account destination, final Account temp)
    {
        this.source = wrap(source).assignRole(Account_Source.class);
        this.destination = wrap(destination).assignRole(Account_Destination.class);
        this.temp = temp == null ? null : wrap(temp);
    }

    /**
     * Transfer amount from source to destination
     * @param amount the amount to transfer
     */
    public void transferFromSourceToDestination(final Double amount)
    {
        //--- Interaction:
        source.transfer(amount, destination);
    }

    /**
     * Transfer amount from source to destination while traversing a temporary account
     * @param amount the amount to transfer
     */
    public void transferFromSourceToDestinationViaTemporary(final Double amount)
    {
        Objects.requireNonNull(temp, "Temporary account must be provided for this use case.");

        var tempDestination = temp.assignRole(Account_Destination.class);
        source.transfer(amount, tempDestination);

        var tempSource = tempDestination.assignRole(Account_Source.class);
        tempSource.transfer(amount, destination);
    }
}
