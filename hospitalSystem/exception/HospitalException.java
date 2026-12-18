package exception;


public class HospitalException extends RuntimeException
{
    private static final String DEFAULT_MESSAGE = "Something went wrong, please try again";

    public HospitalException() {super(DEFAULT_MESSAGE);}
    public HospitalException(String message) {super(cleanMessage(message));}
    public HospitalException(String message, Throwable cause) {super(cleanMessage(message), cause);}

    public String getUserMessage() {return getMessage();}

    // for the GUI
    public static String friendlyMessageOf(Throwable error)
    {
        if (error instanceof HospitalException) {return error.getMessage();}
        else {return DEFAULT_MESSAGE;}
    }

    private static String cleanMessage(String message)
    {
        if (message == null || message.trim().isEmpty()) {return DEFAULT_MESSAGE;}
        else {return message.trim();}
    }
}

/*
=> HospitalException() -> almost never used, it's for the subclasses
=> HospitalException(message) -> a general business-rule failure that isn't validation, persistence or permissions
=> HospitalException(String message, Throwable cause) -> subclasses use it
*/