package cm2601.model;

import cm2601.exception.InvalidReportException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpecialRequirementsTest {

    @Test
    void unlabelledBriefExamplesBecomeEquipment() throws Exception {
        SpecialRequirements parsed = SpecialRequirements.parse("climbing equipment, animal carrier");
        assertTrue(parsed.getSkills().isEmpty());
        assertEquals(2, parsed.getEquipment().size());
        assertTrue(parsed.getEquipment().contains(Equipment.parseForIncident("Climbing Equipment")));
        assertTrue(parsed.getEquipment().contains(Equipment.parseForIncident(" animal   carrier ")));
    }

    @Test
    void labelledCustomSkillIsKeptAndANoteDoesNotBecomeARequirement() throws Exception {
        SpecialRequirements parsed = SpecialRequirements.parse(
                "skill: abseiling, equipment: custom box, note: nest, please bring a towel");
        assertTrue(parsed.getSkills().contains(Skill.parseForIncident("Abseiling")));
        assertTrue(parsed.getEquipment().contains(Equipment.parseForIncident("custom box")));
        assertTrue(parsed.getNotes().contains("nest, please bring a towel"));
    }

    @Test
    void blankLabelIsRejected() {
        assertThrows(InvalidReportException.class, () -> SpecialRequirements.parse("skill:"));
    }

    @Test
    void internationalContactIsAcceptedAndLettersAreNot() throws Exception {
        assertEquals("+94 77 123 4567", Reporter.requireContact("+94 77 123 4567"));
        assertEquals("+44 7700 900123", Reporter.requireContact("+44 7700 900123"));
        assertEquals("(020) 7946 0018", Reporter.requireContact("(020) 7946 0018"));
        assertEquals("0771234567", Reporter.requireContact("0771234567"));
        assertThrows(InvalidReportException.class, () -> Reporter.requireContact("call me later"));
        assertThrows(InvalidReportException.class, () -> Reporter.requireContact("12345"));
        assertThrows(InvalidReportException.class, () -> Reporter.requireContact("1234321"));
    }
}
