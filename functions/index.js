const { onDocumentCreated } = require("firebase-functions/v2/firestore");
const admin = require("firebase-admin");
admin.initializeApp();

exports.onNotificationCreated = onDocumentCreated("notifications/{notifId}", async (event) => {
    const data = event.data.data();
    if (!data) return null;

    const recipientId = data.recipientId;
    if (!recipientId) return null;

    try {
        const tokensSnap = await admin.firestore()
            .collection('users').doc(recipientId)
            .collection('tokens').get();

        const tokens = tokensSnap.docs.map(doc => doc.id);

        if (tokens.length === 0) {
            console.log("No se encontraron tokens para el usuario:", recipientId);
            return null;
        }

        const message = {
            tokens: tokens,
            notification: {
                title: data.titulo || "Kora",
                body: data.mensaje || "",
            },
            data: {
                groupId: data.groupId || "",
                tipo: data.tipo || ""
            },
            android: {
                priority: "high",
                notification: {
                    sound: "default",
                    channelId: "kora_urgent_v2",
                    priority: "high",
                    clickAction: "com.kora.app.MainActivity"
                }
            }
        };

        const response = await admin.messaging().sendEachForMulticast(message);
        console.log(response.successCount + ' mensajes enviados con éxito');
        return response;

    } catch (error) {
        console.error("Error enviando notificación:", error);
        return null;
    }
});