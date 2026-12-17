package com.thepantry.recipeservice.application.common;

import java.util.function.Supplier;

/**
 * Runs a unit of work atomically: either every write inside it is committed, or none is.
 */
public interface ITransactionRunner {

    <T> T inTransaction(Supplier<T> work);
}
