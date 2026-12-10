package com.emrekiziltoprak.courier.payment.service;

import com.emrekiziltoprak.courier.contract.command.payment.AuthorizePayment;
import com.emrekiziltoprak.courier.contract.command.payment.CapturePayment;
import com.emrekiziltoprak.courier.contract.event.Event;

public interface PaymentService {
    Event authorizePayment(AuthorizePayment cmd);

    //transforms authorized state to captured
    Event capturePayment(CapturePayment cmd);
}
