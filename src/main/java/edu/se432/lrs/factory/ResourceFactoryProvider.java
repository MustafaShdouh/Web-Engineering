package edu.se432.lrs.factory;

import edu.se432.lrs.exception.ValidationException;
import edu.se432.lrs.model.ResourceType;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * The ONLY place in LabRes that connects a {@link ResourceType} to a concrete class. Everybody who
 * needs to build a resource asks here for the right factory: the DAO with the {@code type} column
 * of a row, the service with the {@code type} field of a form. There is no {@code switch} on the
 * type anywhere else: adding a fifth type means one new factory and one line in the list below.
 */
public final class ResourceFactoryProvider {

    private static final Map<ResourceType, ResourceFactory> FACTORIES = new EnumMap<>(ResourceType.class);

    static {
        for (ResourceFactory f : List.of(new LaboratoryFactory(), new ComputerWorkstationFactory(),
                new ScientificEquipmentFactory(), new MeetingRoomFactory())) {
            FACTORIES.put(f.getType(), f);
        }
    }

    private ResourceFactoryProvider() {
    }

    public static ResourceFactory forType(ResourceType type) {
        ResourceFactory f = type == null ? null : FACTORIES.get(type);
        if (f == null) {
            throw new ValidationException("type", "Choose a valid resource type.");
        }
        return f;
    }

    /** Same, from the enum name sent by a form or stored in the database. */
    public static ResourceFactory forType(String code) {
        if (code == null || code.isBlank()) {
            throw new ValidationException("type", "Choose a valid resource type.");
        }
        try {
            return forType(ResourceType.valueOf(code.trim()));
        } catch (IllegalArgumentException e) {
            throw new ValidationException("type", "Choose a valid resource type.");
        }
    }
}
