package exception;


// for invalid operations in scenario 1
public class UnauthorizedException extends HospitalException
{
    private static final String DEFAULT_MESSAGE = "You don't have permission for this operation, contact your administrator";

    public UnauthorizedException() {super(DEFAULT_MESSAGE);}
    public UnauthorizedException(String message) {super(cleanMessage(message));}

    private static String cleanMessage(String message)
    {
        if (message == null || message.trim().isEmpty()) {return DEFAULT_MESSAGE;}
        else {return message.trim();}
    }
}

/*
=> UnauthorizedException() -> plain "you can't do this"
=> UnauthorizedException(message) -> for a specific rule that we invented for the hospital system
*/