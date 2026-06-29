package tz.co.kobatrust.identity_group.application.usecase;

public class GroupNotFoundException extends RuntimeException {
    public GroupNotFoundException(String message) {
        super(message);
    }
}
