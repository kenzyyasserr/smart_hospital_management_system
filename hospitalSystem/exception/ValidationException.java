package exception;

// when the user's entered data can't be accepted
public class ValidationException extends HospitalException
{
    private static final String DEFAULT_MESSAGE = "Some of the information you entered isn't valid. Please check it and try again";

    public ValidationException() {super(DEFAULT_MESSAGE);}
    public ValidationException(String message) {super(cleanMessage(message));}

    private static String cleanMessage(String message)
    {
        if (message == null || message.trim().isEmpty()) {return DEFAULT_MESSAGE;}
        else {return message.trim();}
    }
}

/*
=> ValidationException() -> just in case, unauthorized exceptions already do the job
=> ValidationException(message) -> validating the entered data like making sure that the entered phone number is 11-digit
*/