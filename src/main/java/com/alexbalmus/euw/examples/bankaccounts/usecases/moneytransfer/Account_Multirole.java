package com.alexbalmus.euw.examples.bankaccounts.usecases.moneytransfer;

import java.util.Objects;

import org.apache.commons.lang3.Validate;

import com.alexbalmus.euw.common.Role;
import com.alexbalmus.euw.examples.bankaccounts.entities.Account;

/**
 * An all-potential-roles wrapper combining source and destination roles
 */
interface Account_Multirole extends Account_Source, Account_Destination
{
    /**
     * Static method for wrapping an Account entity with a multirole wrapper
     *
     * @param account the entity to wrap; must not be null
     *
     * @return a multirole wrapper for the entity
     */
    static Role<Account> wrap(final Account account)
    {
        Objects.requireNonNull(account, "Account entity must be provided.");

        return (Account_Multirole) () -> account;
    }
}

/**
 * Destination account role wrapper
 */
interface Account_Destination extends Role<Account>
{
    default void receive(final Double amount)
    {
        this.unwrap().deposit(amount);
    }
}

/**
 * Source account role wrapper
 */
interface Account_Source extends Role<Account>
{
    default void transfer(final Double amount, final Account_Destination destination)
    {
        Objects.requireNonNull(amount, "Transfer amount must be provided.");
        Objects.requireNonNull(destination, "Destination account must be provided.");

        Validate.isTrue(this != destination && !this.unwrap().equals(destination.unwrap()),
            "Source and destination can't be the same.");

        this.unwrap().withdraw(amount);
        destination.receive(amount);
    }
}