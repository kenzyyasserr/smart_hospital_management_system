package exception;


// csv error handling
public class PersistenceException extends HospitalException
{
    private static final String DEFAULT_MESSAGE = "Hospital data couldn't be read or saved";

    public PersistenceException() {super(DEFAULT_MESSAGE);}
    public PersistenceException(String message){super(cleanMessage(message));}
    public PersistenceException(String message, Throwable cause){super(cleanMessage(message), cause);}

    private static String cleanMessage(String message)
    {
        if (message == null || message.trim().isEmpty()) {return DEFAULT_MESSAGE;}
        else {return message.trim();}
    }
}


/*
=> PersistenceException() -> when there's nothing specific to say. It uses the default message
=> PersistenceException(String message) -> when we have our own message but no underlying error
=> PersistenceException(String message, Throwable cause) -> when a lower-level error caused the failure, like an IOException while writing
*/