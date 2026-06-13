package org.springframework.data.rest.core.event;

import java.io.Serial;

/**
 * Event emitted after an entity is read.
 *
 * @author Jon Brisbin
 */
public class AfterReadEvent extends RepositoryEvent {

	private static final @Serial long serialVersionUID = -8232669422661820373L;

	public AfterReadEvent(Object source) {
		super(source);
	}
}
