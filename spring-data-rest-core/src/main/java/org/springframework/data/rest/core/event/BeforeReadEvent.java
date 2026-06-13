package org.springframework.data.rest.core.event;

import java.io.Serial;

/**
 * Event emitted before a resource is read.
 *
 * @author Greg Turnquist
 */
public class BeforeReadEvent extends RepositoryEvent {

	private static final @Serial long serialVersionUID = 7826458492371586432L;

	public BeforeReadEvent(Object source) {
		super(source);
	}
}
