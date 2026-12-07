package com.alexbalmus.euw.common;

/**
 * Basic role wrapper interface
 * @param <E> the generic type of the entity to be wrapped
 */
public interface Role<E>
{
    /**
     * @return a reference to the wrapped entity
     */
    E unwrap();

    /**
     * Generic method that allows choosing a specific role to play
     * @param roleType the type of the role to play
     * @return a reference to the wrapper with the selected role
     */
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
