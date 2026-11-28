"""Copy the EngMaster schema from MySQL/MariaDB to MongoDB Atlas."""

import os
from collections import defaultdict
from datetime import date, datetime, time
from getpass import getpass
from hashlib import sha256

import pymysql
from bson import Int64
from gridfs import GridFSBucket
from gridfs.errors import FileExists
from pymongo import MongoClient


DATABASE = "engmaster"
INLINE_LIMIT = 8 * 1024 * 1024
TABLES = {
    "user": ("user_id", {"user_avatar": "UserAvatar"}),
    "course": ("course_id", {"image_avatar": "imageAvatar"}),
    "session": ("session_id", {}),
    "test": ("test_id", {}),
    "grammar": ("grammar_id", {}),
    "vocab": ("vocab_id", {}),
    "quizz": ("quizz_id", {
        "answera": "AnswerA", "answerb": "AnswerB", "answerc": "AnswerC",
        "answerd": "AnswerD", "correct_answer": "CorrectAnswer",
    }),
    "progress": ("progress_id", {}),
    "become_lec_request": ("request_id", {}),
}
CURRENT_SESSION = (
    "session_id", "session_name", "description", "ordinal_number", "progress_percentage"
)
CURRENT_TEST = ("test_id", "test_title", "current_score", "time_spent_minutes")


def camel_case(name):
    first, *rest = name.split("_")
    return first + "".join(part.capitalize() for part in rest)


def bson_value(column, value):
    if value is None:
        return None
    if column.endswith("_id"):
        return Int64(value)
    if column == "status" and isinstance(value, bytes):
        return any(value)
    if isinstance(value, date) and not isinstance(value, datetime):
        return datetime.combine(value, time.min)
    return value


def completed_ids(cursor, table, column):
    cursor.execute(f"SELECT progress_id, {column} FROM {table}")
    completed = defaultdict(list)
    for progress_id, value in cursor:
        completed[progress_id].append(bson_value(column, value))
    return completed


def embedded_details(row, columns):
    details = {
        camel_case(column): bson_value(column, row.pop(column))
        for column in columns
    }
    return details if any(value is not None for value in details.values()) else None


def store_large_files(bucket, collection, document):
    for field, value in list(document.items()):
        if isinstance(value, bytes) and len(value) > INLINE_LIMIT:
            name = f"{collection}/{document['_id']}/{field}"
            file_id = f"{name}/{sha256(value).hexdigest()}"
            try:
                bucket.upload_from_stream_with_id(file_id, name, value)
            except FileExists:
                if bucket.find({"_id": file_id}).next().length != len(value):
                    raise
            del document[field]
            document[field + "GridFsId"] = file_id


def migrate(source, target):
    bucket = GridFSBucket(target)
    with source.cursor() as cursor:
        cursor.execute("START TRANSACTION WITH CONSISTENT SNAPSHOT, READ ONLY")
        sessions = completed_ids(cursor, "progress_completed_sessions", "session_id")
        tests = completed_ids(cursor, "progress_completed_tests", "test_id")
        cursor.execute(
            "SELECT COUNT(*) FROM information_schema.tables "
            "WHERE table_schema = DATABASE() AND table_name = 'personal_vocab'"
        )
        tables = dict(TABLES)
        if cursor.fetchone()[0]:
            tables["personal_vocab"] = ("id", {})

    with source.cursor(pymysql.cursors.SSDictCursor) as cursor:
        for collection, (id_column, field_names) in tables.items():
            inserted = existing = 0
            cursor.execute(f"SELECT * FROM `{collection}` ORDER BY `{id_column}`")
            for row in cursor:
                row_id = Int64(row.pop(id_column))
                extra = {}
                if collection == "progress":
                    extra = {
                        "currentSession": embedded_details(row, CURRENT_SESSION),
                        "currentTest": embedded_details(row, CURRENT_TEST),
                        "completedSessionIds": sessions.get(row_id, []),
                        "completedTestIds": tests.get(row_id, []),
                    }
                document = {
                    field_names.get(column, camel_case(column)): bson_value(column, value)
                    for column, value in row.items()
                }
                document.update(extra, _id=row_id)
                if collection == "personal_vocab":
                    document["word"] = document["word"].strip().lower()
                    mastered = document["mastered"]
                    document["mastered"] = any(mastered) if isinstance(mastered, bytes) else bool(mastered)
                target.id_sequence.update_one(
                    {"_id": collection}, {"$max": {"value": row_id}}, upsert=True
                )
                if target[collection].find_one({"_id": row_id}, {"_id": 1}):
                    existing += 1
                    continue
                store_large_files(bucket, collection, document)
                lookup = (
                    {"userId": document["userId"], "word": document["word"]}
                    if collection == "personal_vocab" else {"_id": row_id}
                )
                result = target[collection].update_one(lookup, {"$setOnInsert": document}, upsert=True)
                inserted += result.upserted_id is not None
                existing += result.upserted_id is None
            print(f"{collection}: {inserted} imported, {existing} already exist")


def main():
    uri = os.environ.get("MONGODB_URI")
    if not uri:
        raise SystemExit("Set MONGODB_URI before running the migration.")

    password = os.environ.get("MYSQL_PASSWORD")
    if password is None:
        password = getpass("XAMPP MySQL password (press Enter if blank): ")

    with MongoClient(uri, serverSelectionTimeoutMS=10000) as client:
        client.admin.command("ping")
        with pymysql.connect(
            host=os.environ.get("MYSQL_HOST", "127.0.0.1"),
            port=int(os.environ.get("MYSQL_PORT", "3306")),
            user=os.environ.get("MYSQL_USER", "root"),
            password=password,
            database=os.environ.get("MYSQL_DATABASE", "EngMaster"),
            charset="utf8mb4",
        ) as source:
            migrate(source, client[DATABASE])


if __name__ == "__main__":
    main()
