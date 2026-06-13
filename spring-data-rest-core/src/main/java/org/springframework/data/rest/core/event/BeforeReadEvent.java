package org.springframework.data.rest.core.event;

import java.io.Serial;

/**
 * Event emitted before an entity is read.
 *
 * @author Jon Brisbin
 */
public class BeforeReadEvent extends RepositoryEvent {

	private static final @Serial long serialVersionUID = -3047516192800321970L;

	public BeforeReadEvent(Object source) {
		super(source);
	}
}
