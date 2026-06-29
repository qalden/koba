package tz.co.kobatrust.identity_group.application.usecase;

public class MemberNotFoundException extends RuntimeException {
    public MemberNotFoundException(String message) {
        super(message);
    }
}
