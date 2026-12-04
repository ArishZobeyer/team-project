package use_case.categorize_activity;

import use_case.dao_interfaces.ActivityDataAccessInterface;

/**
 * Storage interface required by the Categorize Activity use case.
 * Inherits getActivities() and save() from ActivityDataAccessInterface.
 */
public interface CategorizeActivityDataAccessInterface extends ActivityDataAccessInterface {
}