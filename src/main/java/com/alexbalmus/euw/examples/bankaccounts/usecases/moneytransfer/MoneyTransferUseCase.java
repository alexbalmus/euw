package com.alexbalmus.euw.examples.bankaccounts.usecases.moneytransfer;

import static com.alexbalmus.euw.examples.bankaccounts.usecases.moneytransfer.Account_Multirole.wrap;

import org.apache.commons.lang3.Validate;

import com.alexbalmus.euw.common.Role;
import com.alexbalmus.euw.examples.bankaccounts.entities.Account;

import java.util.Objects;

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
        transferMoney(source, destination, amount);
    }

    /**
     * Transfer amount from source to destination while traversing a temporary account
     * @param amount the amount to transfer
     */
    public void transferFromSourceToDestinationViaTemporary(final Double amount)
    {
        Objects.requireNonNull(this.temp, "Temporary account must be provided for this use case.");

        transferMoney(
            source,
            temp.assignRole(Account_Destination.class),
            amount);

        transferMoney(
            temp.assignRole(Account_Source.class),
            destination,
            amount);
    }

    /**
     * The parametrized use case method that performs the setup of necessary roles and kicks off the interaction
     *
     * @param source the source wrapper
     * @param destination the destination wrapper
     * @param amount the amount to transfer
     */
    private void transferMoney(
        final Account_Source source,
        final Account_Destination destination,
        final Double amount)
    {
        Objects.requireNonNull(source, "Source account must be provided.");
        Objects.requireNonNull(destination, "Destination account must be provided.");
        Objects.requireNonNull(amount, "Amount must be provided.");

        Validate.isTrue(source != destination,
            "Source and destination can't be the same.");

        //--- Interaction:
        source.transfer(amount, destination);
    }
}
