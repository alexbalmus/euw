package com.alexbalmus.euw.examples.bankaccounts.usecases.moneytransfer;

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
     * @param account the entity to wrap
     *
     * @return a multirole wrapper for the entity
     */
    static Role<Account> wrap(final Account account)
    {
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
        unwrap().deposit(amount);
    }
}

/**
 * Source account role wrapper
 */
interface Account_Source extends Role<Account>
{
    default void transfer(final Double amount, final Account_Destination destination)
    {
        if (unwrap() == destination.unwrap())
        {
            throw new IllegalArgumentException("Source and destination can't be the same.");
        }

        unwrap().withdraw(amount);
        destination.receive(amount);
    }
}