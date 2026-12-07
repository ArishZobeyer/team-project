package entity;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ActivityCategoryTest {

    // ---------- construction ----------

    @Test
    void constructorKeepsName() {
        assertEquals("Reading", new ActivityCategory("Reading").getName());
    }

    @Test
    void constructorTrimsName() {
        assertEquals("Reading", new ActivityCategory("  Reading  ").getName());
    }

    @Test
    void constructorRejectsNullAndBlankNames() {
        assertThrows(IllegalArgumentException.class, () -> new ActivityCategory(null));
        assertThrows(IllegalArgumentException.class, () -> new ActivityCategory(""));
        assertThrows(IllegalArgumentException.class, () -> new ActivityCategory("   "));
    }

    // ---------- predefined categories ----------

    @Test
    void predefinedCategoriesHaveExpectedNames() {
        assertEquals("Studying", ActivityCategory.STUDYING.getName());
        assertEquals("Entertainment", ActivityCategory.ENTERTAINMENT.getName());
        assertEquals("Eating", ActivityCategory.EATING.getName());
        assertEquals("Work", ActivityCategory.WORK.getName());
        assertEquals("Exercise", ActivityCategory.EXERCISE.getName());
        assertEquals("Sleep", ActivityCategory.SLEEP.getName());
        assertEquals("Social", ActivityCategory.SOCIAL.getName());
        assertEquals("Chores", ActivityCategory.CHORES.getName());
        assertEquals("Travel", ActivityCategory.TRAVEL.getName());
        assertEquals("Personal care", ActivityCategory.PERSONAL_CARE.getName());
        assertEquals("Other", ActivityCategory.OTHER.getName());
        assertEquals("Uncategorized", ActivityCategory.UNCATEGORIZED.getName());
    }

    @Test
    void defaultsListsEveryPredefinedCategoryExceptUncategorized() {
        List<ActivityCategory> defaults = ActivityCategory.defaults();

        assertEquals(List.of(
                ActivityCategory.STUDYING, ActivityCategory.ENTERTAINMENT, ActivityCategory.EATING,
                ActivityCategory.WORK, ActivityCategory.EXERCISE, ActivityCategory.SLEEP,
                ActivityCategory.SOCIAL, ActivityCategory.CHORES, ActivityCategory.TRAVEL,
                ActivityCategory.PERSONAL_CARE, ActivityCategory.OTHER), defaults);
        assertFalse(defaults.contains(ActivityCategory.UNCATEGORIZED));
    }

    @Test
    void defaultsIsReadOnly() {
        assertThrows(UnsupportedOperationException.class,
                () -> ActivityCategory.defaults().add(new ActivityCategory("Reading")));
    }

    // ---------- fromLabel ----------

    @Test
    void fromLabelFindsEveryDefaultByItsOwnName() {
        for (ActivityCategory category : ActivityCategory.defaults()) {
            assertSame(category, ActivityCategory.fromLabel(category.getName()));
        }
    }

    @Test
    void fromLabelIgnoresCase() {
        assertSame(ActivityCategory.STUDYING, ActivityCategory.fromLabel("studying"));
        assertSame(ActivityCategory.PERSONAL_CARE, ActivityCategory.fromLabel("PERSONAL CARE"));
    }

    @Test
    void fromLabelIgnoresSurroundingWhitespace() {
        assertSame(ActivityCategory.SLEEP, ActivityCategory.fromLabel("  Sleep \n"));
    }

    @Test
    void fromLabelStripsQuotesAndTrailingPeriod() {
        assertSame(ActivityCategory.WORK, ActivityCategory.fromLabel("\"Work\""));
        assertSame(ActivityCategory.WORK, ActivityCategory.fromLabel("'Work'"));
        assertSame(ActivityCategory.WORK, ActivityCategory.fromLabel("`Work`"));
        assertSame(ActivityCategory.WORK, ActivityCategory.fromLabel("Work."));
        assertSame(ActivityCategory.EXERCISE, ActivityCategory.fromLabel("\"Exercise.\""));
    }

    @Test
    void fromLabelGivesUncategorizedForNullOrBlank() {
        assertSame(ActivityCategory.UNCATEGORIZED, ActivityCategory.fromLabel(null));
        assertSame(ActivityCategory.UNCATEGORIZED, ActivityCategory.fromLabel(""));
        assertSame(ActivityCategory.UNCATEGORIZED, ActivityCategory.fromLabel("   "));
    }

    @Test
    void fromLabelGivesOtherForUnknownLabels() {
        assertSame(ActivityCategory.OTHER, ActivityCategory.fromLabel("Gardening"));
    }

    @Test
    void fromLabelDoesNotRecogniseTheWordUncategorized() {
        // UNCATEGORIZED is not one of the defaults, so its own name comes back as OTHER.
        assertSame(ActivityCategory.OTHER, ActivityCategory.fromLabel("Uncategorized"));
    }

    // ---------- equality and text ----------

    @Test
    void categoryEqualsItself() {
        ActivityCategory category = new ActivityCategory("Reading");

        assertTrue(category.equals(category));
    }

    @Test
    void categoryIsNotEqualToNullOrOtherTypes() {
        ActivityCategory category = new ActivityCategory("Reading");

        assertFalse(category.equals(null));
        assertFalse(category.equals("Reading"));
    }

    @Test
    void categoriesWithSameNameIgnoringCaseAreEqual() {
        ActivityCategory lower = new ActivityCategory("reading");
        ActivityCategory upper = new ActivityCategory("READING");

        assertTrue(lower.equals(upper));
        assertEquals(lower.hashCode(), upper.hashCode());
    }

    @Test
    void categoriesWithDifferentNamesAreNotEqual() {
        assertFalse(new ActivityCategory("Reading").equals(new ActivityCategory("Writing")));
    }

    @Test
    void toStringIsTheName() {
        assertEquals("Personal care", ActivityCategory.PERSONAL_CARE.toString());
    }
}
