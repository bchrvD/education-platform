#!/bin/sh

set -eu

BOOTSTRAP_SERVER="${KAFKA_BOOTSTRAP_SERVER:-kafka:29092}"
KAFKA_TOPICS="/opt/kafka/bin/kafka-topics.sh"

create_topic() {
    "$KAFKA_TOPICS" \
        --bootstrap-server "$BOOTSTRAP_SERVER" \
        --create \
        --if-not-exists \
        --topic "$1" \
        --partitions 3 \
        --replication-factor 1
}

echo "Creating Kafka topics..."

create_topic education.enrollment.v1
create_topic education.assignment.v1
create_topic education.grade.v1

echo "Kafka topics initialized successfully."

"$KAFKA_TOPICS" \
    --bootstrap-server "$BOOTSTRAP_SERVER" \
    --list
